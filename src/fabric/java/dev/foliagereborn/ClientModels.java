package dev.foliagereborn;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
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

    public static boolean supports(BlockState state) {
        return sources.containsKey(state.getBlock());
    }

    public static void reload() {
        var atlas = net.minecraft.client.Minecraft.getInstance().getTextureAtlas(
                net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS);
        var active = new IdentityHashMap<Block, MeshSource>();
        var sprays = new HashSet<TextureAtlasSprite>();
        for (var species : LeafSpecies.vanilla(false)) {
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
