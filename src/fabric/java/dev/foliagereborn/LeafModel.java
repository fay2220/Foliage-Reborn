package dev.foliagereborn;

import java.util.List;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.block.model.ItemOverrides;

public record LeafModel(BakedModel original, List<BakedQuad> quads) implements BakedModel {
    private static final Direction[] FACES = Direction.values();
    private static final int DOWN = 1 << Direction.DOWN.ordinal();

    public static LeafModel create(BlockAndTintGetter level, BlockPos pos, BlockState state, BakedModel original) {
        var entry = ClientModels.sources.get(state.getBlock());
        if (entry == null) return null;
        var overlap = entry.overlap();
        var source = entry.source();
        var cursor = new BlockPos.MutableBlockPos();
        int walls = 0;
        int leafMask = 0;
        int logs = 0;
        boolean openBelow = false;
        boolean snowAbove = false;
        for (var face : FACES) {
            var neighbor = level.getBlockState(cursor.setWithOffset(pos, face));
            if (neighbor.is(BlockTags.LEAVES)) leafMask |= 1 << face.ordinal();
            if (overlap.contains(neighbor.getBlock())) continue;
            if (face == Direction.DOWN) openBelow = neighbor.isAir();
            if (neighbor.is(BlockTags.LOGS)) logs |= 1 << face.ordinal();
            if (face == Direction.UP && neighbor.is(Blocks.SNOW)) {
                snowAbove = true;
            } else if (!neighbor.isAir()) {
                walls |= 1 << face.ordinal();
            }
        }
        // A spray can curl around a log edge only if its path is open on
        // the leaf side and the adjoining cell beside the log is air.
        int drapes = 0;
        int edges = 0;
        boolean spruceTip = logs == DOWN && walls == DOWN && state.is(Blocks.SPRUCE_LEAVES);
        if (Integer.bitCount(logs) == 1 && (!snowAbove || spruceTip)) {
            var log = FACES[Integer.numberOfTrailingZeros(logs)];
            for (var face : FACES) {
                int bit = 1 << face.ordinal();
                if (face.getAxis() == log.getAxis() || (walls & bit) != 0) continue;
                cursor.setWithOffset(pos, log).move(face);
                if (!level.getBlockState(cursor).isAir()) continue;
                if (spruceTip && (leafMask & bit) != 0) drapes |= bit;
                else if (!snowAbove) edges |= bit;
            }
        }
        var geometry = source.meshes.get(pos.getX(), pos.getY(), pos.getZ(), walls, leafMask, snowAbove,
                openBelow, logs, drapes, edges, ClientLod.detail(pos));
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
