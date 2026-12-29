package dev.foliagereborn;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

final class LeafGeometry {
    private static final Direction[] FACES = Direction.values();
    private static final int DOWN = 1 << Direction.DOWN.ordinal();

    static List<BakedQuad> build(BlockAndTintGetter level, BlockPos pos, BlockState state, SprigMeshes meshes,
                                 Set<Block> overlap, Predicate<Block> enabled) {
        var cursor = new BlockPos.MutableBlockPos();
        int walls = 0;
        int leafMask = 0;
        int logs = 0;
        int bark = 0;
        BlockState wood = null;
        boolean openBelow = false;
        boolean snowAbove = false;
        for (var face : FACES) {
            var neighbor = level.getBlockState(cursor.setWithOffset(pos, face));
            if (neighbor.is(BlockTags.LEAVES)) leafMask |= 1 << face.ordinal();
            if (overlap.contains(neighbor.getBlock()) && enabled.test(neighbor.getBlock())) continue;
            if (face == Direction.DOWN) openBelow = neighbor.isAir();
            if (neighbor.is(BlockTags.LOGS) || (meshes.bop == SprigMeshes.Bop.NULL && isNullTrunk(neighbor))) {
                logs |= 1 << face.ordinal();
                if (neighbor.hasProperty(RotatedPillarBlock.AXIS)
                        && neighbor.getValue(RotatedPillarBlock.AXIS) != face.getAxis()) {
                    bark |= 1 << face.ordinal();
                    wood = neighbor;
                }
            }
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
        Direction corner = null;
        int joins = 0;
        boolean spruceTip = logs == DOWN && walls == DOWN && (state.is(Blocks.SPRUCE_LEAVES) || meshes.coniferTip());
        if (Integer.bitCount(logs) == 1 && (!snowAbove || spruceTip || wood != null)) {
            var log = FACES[Integer.numberOfTrailingZeros(logs)];
            for (var face : FACES) {
                int bit = 1 << face.ordinal();
                if (face.getAxis() == log.getAxis() || (walls & bit) != 0) continue;
                // Cross a seam only if the next cell also has overlapping foliage
                // in front of a continuation of this exact trunk or branch.
                boolean alongWood = wood != null && (leafMask & bit) != 0
                        && face.getAxis() == wood.getValue(RotatedPillarBlock.AXIS);
                if (snowAbove && !spruceTip && !alongWood) continue;
                cursor.setWithOffset(pos, log).move(face);
                var adjacent = level.getBlockState(cursor);
                if (alongWood && adjacent.is(wood.getBlock())
                        && adjacent.getValue(RotatedPillarBlock.AXIS) == face.getAxis()) joins |= bit;
                if (!adjacent.isAir()) {
                    // Two leaf blocks can meet around a bark corner. Only the
                    // clockwise owner covers it. The intervening cell was
                    // checked against walls above, and the far end must be foliage.
                    if (wood != null && !snowAbove && overlap.contains(adjacent.getBlock())
                            && enabled.test(adjacent.getBlock())
                            && log.getOpposite().getClockWise(wood.getValue(RotatedPillarBlock.AXIS)) == face) {
                        corner = face;
                    }
                    continue;
                }
                if (spruceTip && (leafMask & bit) != 0) drapes |= bit;
                else if (!snowAbove) edges |= bit;
            }
        }
        boolean mossy = meshes.bop == SprigMeshes.Bop.WILLOW
                && state.getBlock().getStateDefinition().getProperty("mossy") instanceof BooleanProperty property
                && state.getValue(property);
        return meshes.get(pos.getX(), pos.getY(), pos.getZ(), walls, leafMask, snowAbove,
                openBelow, logs, drapes, edges, bark, joins, corner, ClientLod.detail(pos), mossy);
    }

    // BOP's null_tree uses null_block as its trunk. It does not carry the logs tag.
    private static boolean isNullTrunk(BlockState state) {
        var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id != null && id.getNamespace().equals("biomesoplenty") && id.getPath().equals("null_block");
    }

    private LeafGeometry() {}
}
