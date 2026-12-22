package dev.foliagereborn;

import java.util.List;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.block.model.ItemOverrides;

public record LeafModel(BakedModel original, List<BakedQuad> quads) implements BakedModel {

    public static LeafModel create(BlockAndTintGetter level, BlockPos pos, BlockState state, BakedModel original) {
        var entry = ClientModels.sources.get(state.getBlock());
        if (entry == null || !ClientModels.enabled(state.getBlock())) return null;
        var geometry = LeafGeometry.build(level, pos, state, entry.source().meshes, entry.overlap(), ClientModels::enabled);
        return new LeafModel(original, geometry);
    }

    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
        return side == null ? quads : List.of();
    }
    public boolean useAmbientOcclusion() { return false; }
    public boolean isGui3d() { return original.isGui3d(); }
    public boolean usesBlockLight() { return original.usesBlockLight(); }
    public boolean isCustomRenderer() { return false; }
    public TextureAtlasSprite getParticleIcon() { return original.getParticleIcon(); }
    public ItemTransforms getTransforms() { return original.getTransforms(); }
    public ItemOverrides getOverrides() { return original.getOverrides(); }
}
