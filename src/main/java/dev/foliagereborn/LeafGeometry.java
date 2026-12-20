package dev.foliagereborn;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

final class LeafGeometry {
    private static final Direction[] FACES = Direction.values();
    private static final int DOWN = 1 << Direction.DOWN.ordinal();

    static List<BakedQuad> build(BlockAndTintGetter level, BlockPos pos, BlockState state, SprigMeshes meshes,
                                 Set<Block> overlap, Predicate<Block> enabled) {
        var cursor = new BlockPos.MutableBlockPos();
        int walls = 0;
        int leafMask = 0;
        int logs = 0;
        boolean openBelow = false;
        boolean snowAbove = false;
        for (var face : FACES) {
            var neighbor = level.getBlockState(cursor.setWithOffset(pos, face));
            if (neighbor.is(BlockTags.LEAVES)) leafMask |= 1 << face.ordinal();
            if (overlap.contains(neighbor.getBlock()) && enabled.test(neighbor.getBlock())) continue;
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
        return meshes.get(pos.getX(), pos.getY(), pos.getZ(), walls, leafMask, snowAbove,
                openBelow, logs, drapes, edges, ClientLod.detail(pos));
    }

    private LeafGeometry() {}
}
