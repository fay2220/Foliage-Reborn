package dev.foliagereborn;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ClientModels {
    private static final Logger LOG = LoggerFactory.getLogger(FoliageReborn.ID);

    record Entry(MeshSource source, Set<Block> overlap) {}
    static volatile Map<Block, Entry> sources = Map.of();

    // Chunk workers finish with the old cache while new blocks get the new shape.
    static final class MeshSource {
        volatile SprigMeshes meshes;

        MeshSource(SprigMeshes meshes) {
            this.meshes = meshes;
        }
    }

    static void updateShape() {
        var shape = FoliageConfig.Shape.read();
        boolean changed = false;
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

    // Keep Oak's existing resource names so texture overrides still resolve.
    private record Species(Block block, SprigMeshes.Style style, ResourceLocation spray, ResourceLocation crown,
                           List<ResourceLocation> extras) {
        Species(Block block, SprigMeshes.Style style, String prefix) {
            this(block, style, model(prefix + "leaf"), model(prefix + "crown"),
                    extras(prefix.isEmpty() ? "oak_" : prefix));
        }

        private static List<ResourceLocation> extras(String prefix) {
            var names = new ArrayList<ResourceLocation>();
            if (prefix.equals("oak_")) names.add(model("oak_twig"));
            for (String shape : List.of("fork", "fan", "spire")) names.add(model(prefix + shape));
            if (prefix.equals("cherry_")) {
                for (String shape : List.of("bough", "arch", "twig")) names.add(model(prefix + shape));
            }
            return List.copyOf(names);
        }

        private static ResourceLocation model(String name) {
            return Objects.requireNonNull(ResourceLocation.tryBuild(FoliageReborn.ID, "block/" + name));
        }
    }

    private static final Species[] SPECIES = {
            new Species(Blocks.OAK_LEAVES, SprigMeshes.Style.OAK, ""),
            new Species(Blocks.BIRCH_LEAVES, SprigMeshes.Style.BIRCH, "birch_"),
            new Species(Blocks.SPRUCE_LEAVES, SprigMeshes.Style.SPRUCE, "spruce_"),
            new Species(Blocks.JUNGLE_LEAVES, SprigMeshes.Style.JUNGLE, "jungle_"),
            new Species(Blocks.ACACIA_LEAVES, SprigMeshes.Style.ACACIA, "acacia_"),
            new Species(Blocks.DARK_OAK_LEAVES, SprigMeshes.Style.DARK_OAK, "dark_oak_"),
            new Species(Blocks.MANGROVE_LEAVES, SprigMeshes.Style.MANGROVE, "mangrove_"),
            new Species(Blocks.CHERRY_LEAVES, SprigMeshes.Style.CHERRY, "cherry_")
    };

    public static boolean supports(BlockState state) {
        for (var species : SPECIES) {
            if (state.is(species.block())) return true;
        }
        return false;
    }

    public static void reload() {
        var atlas = net.minecraft.client.Minecraft.getInstance().getTextureAtlas(
                net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS);
        var active = new IdentityHashMap<Block, MeshSource>();
        var sprays = new HashSet<TextureAtlasSprite>();
        for (var species : SPECIES) {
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
            active.put(species.block(), new MeshSource(new SprigMeshes(species.style(), crown, outer, FoliageConfig.Shape.read())));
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
    }

    private static TextureAtlasSprite sprite(TextureAtlasSprite sprite) {
        return sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation()) ? null : sprite;
    }
}
