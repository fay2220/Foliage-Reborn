package dev.foliagereborn;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ClientModels {
    private static final Logger LOG = LoggerFactory.getLogger(FoliageReborn.ID);

    record Entry(MeshSource source, Set<Block> overlap) {}
    static volatile Map<Block, Entry> sources = Map.of();
    private static volatile List<LeafSpecies> entries = LeafSpecies.vanilla(true);
    static volatile Set<SprigMeshes.Bop> availableBop = Set.of();

    // Chunk workers finish with the old cache while new blocks get the new shape.
    static final class MeshSource {
        volatile SprigMeshes meshes;

        MeshSource(SprigMeshes meshes) {
            this.meshes = meshes;
        }
    }

    private static volatile Set<Block> disabled = Set.of();
    static boolean enabled(Block block) { return !disabled.contains(block); }
    private static Set<Block> disabledTypes() {
        var off = new HashSet<Block>();
        for (var species : entries) {
            boolean enabled = species.bop() == null ? FoliageConfig.LEAVES.get(species.style()).get()
                    : FoliageConfig.BOP.get() && FoliageConfig.BOP_LEAVES.get(species.bop()).get();
            if (!enabled) off.add(species.block());
        }
        return Set.copyOf(off);
    }

    static void updateShape() {
        var shape = FoliageConfig.Shape.read();
        var next = disabledTypes();
        boolean changed = !disabled.equals(next);
        disabled = next;
        if (changed || !FoliageConfig.RAIN.get()) RainDrips.clear();
        for (var entry : sources.values()) {
            var source = entry.source();
            var replacement = source.meshes.withShape(shape);
            if (replacement != source.meshes) {
                source.meshes = replacement;
                changed = true;
            }
        }
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (changed && mc.level != null) mc.levelRenderer.allChanged();
    }

    public static boolean supports(BlockState state) {
        return enabled(state.getBlock()) && sources.containsKey(state.getBlock());
    }

    public static void reload() {
        var atlas = net.minecraft.client.Minecraft.getInstance().getTextureAtlas(
                net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS);
        var active = new IdentityHashMap<Block, MeshSource>();
        var sprays = new HashSet<TextureAtlasSprite>();
        var registered = new ArrayList<>(LeafSpecies.vanilla(true));
        OptionalLeaves.register(registered);
        entries = List.copyOf(registered);
        disabled = disabledTypes();
        var shape = FoliageConfig.Shape.read();
        var available = java.util.EnumSet.noneOf(SprigMeshes.Bop.class);
        for (var species : entries) {
            var spray = sprite(atlas.apply(species.spray()));
            var crown = sprite(atlas.apply(species.crown()));
            if (spray == null || crown == null) {
                LOG.warn("Foliage Reborn sprites unavailable for {}, retaining original models", species.block());
                continue;
            }
            var outer = new ArrayList<TextureAtlasSprite>();
            outer.add(spray);
            for (var id : species.extras()) {
                var extra = sprite(atlas.apply(id));
                if (extra != null && !outer.contains(extra)) outer.add(extra);
            }
            var branches = new ArrayList<TextureAtlasSprite>();
            for (var id : species.branches()) {
                var branch = sprite(atlas.apply(id));
                if (branch != null) branches.add(branch);
            }
            if (species.bop() != null) {
                if (outer.size() != 4 || branches.size() != 3) {
                    LOG.warn("Incomplete BOP sprites for {}, retaining original models", species.block());
                    continue;
                }
                available.add(species.bop());
            }
            sprays.addAll(branches);
            active.put(species.block(), new MeshSource(new SprigMeshes(species.style(), crown, outer, branches,
                    shape, species.bop())));
            sprays.addAll(outer);
        }
        // Exclude the crown sprites used at the bark, under snow and on spruce drapes.
        WindShader.setSprites(sprays);
        var result = new IdentityHashMap<Block, Entry>();
        // Keep v0.7.1 wall masks for existing leaves, even in mixed builds.
        // Let the new foliage reach across the seam from its own side.
        var supported = Set.copyOf(active.keySet());
        var original = new HashSet<>(Set.of(Blocks.OAK_LEAVES, Blocks.BIRCH_LEAVES, Blocks.SPRUCE_LEAVES));
        original.retainAll(supported);
        var previous = Set.copyOf(original);
        active.forEach((block, meshes) -> {
            var overlap = previous.contains(block) ? previous : supported;
            result.put(block, new Entry(meshes, block == Blocks.OAK_LEAVES ? Set.of(block) : overlap));
        });
        sources = Map.copyOf(result);
        availableBop = Set.copyOf(available);
        LOG.info("Loaded foliage for {} leaf types ({} from Biomes O' Plenty)", sources.size(), available.size());
    }

    private static TextureAtlasSprite sprite(TextureAtlasSprite sprite) {
        return sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation()) ? null : sprite;
    }
}
