package dev.foliagereborn;

import java.util.List;
import java.util.Set;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;

/** Keep transforms and particles from the original model. Replace all in-world geometry. */
final class LeafModel extends BakedModelWrapper<BakedModel> {
    private static final Direction[] FACES = Direction.values();
    private static final int DOWN = 1 << Direction.DOWN.ordinal();
    private static final ModelProperty<List<BakedQuad>> FOLIAGE = new ModelProperty<>();
    private static final ChunkRenderTypeSet LAYERS = ChunkRenderTypeSet.of(RenderType.cutoutMipped());
    private final ClientModels.MeshSource source;
    private final Set<Block> overlap;
    private final Block block;

    LeafModel(BakedModel original, Block block, ClientModels.MeshSource source, Set<Block> overlap) {
        super(original);
        this.block = block;
        this.source = source;
        this.overlap = overlap;
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state,
                                  ModelData input) {
        if (!ClientModels.enabled(block)) return super.getModelData(level, pos, state, input);
        return input.derive().with(FOLIAGE, geometry(level, pos, state)).build();
    }

    List<BakedQuad> geometry(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        var cursor = new BlockPos.MutableBlockPos();
        int walls = 0;
        int leafMask = 0;
        int logs = 0;
        boolean openBelow = false;
        boolean snowAbove = false;
        for (var face : FACES) {
            var neighbor = level.getBlockState(cursor.setWithOffset(pos, face));
            if (neighbor.is(BlockTags.LEAVES)) leafMask |= 1 << face.ordinal();
            if (overlap.contains(neighbor.getBlock()) && ClientModels.enabled(neighbor.getBlock())) continue;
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
        return source.meshes.get(pos.getX(), pos.getY(), pos.getZ(), walls, leafMask, snowAbove,
                openBelow, logs, drapes, edges, ClientLod.detail(pos));
    }

    // Vanilla's corner AO extrapolates light past the block bounds on overhanging quads.
    // Use the terrain lightmap with a baked height and leaf density gradient.
    @Override
    public boolean useAmbientOcclusion(BlockState state, RenderType layer) {
        return !ClientModels.enabled(block) && super.useAmbientOcclusion(state, layer);
    }

    @Override
    public boolean useAmbientOcclusion(BlockState state) {
        return !ClientModels.enabled(block) && super.useAmbientOcclusion(state);
    }

    @Override
    public boolean useAmbientOcclusion() {
        return !ClientModels.enabled(block) && super.useAmbientOcclusion();
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        return ClientModels.enabled(block) ? LAYERS : super.getRenderTypes(state, random, data);
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random,
                                    ModelData data, RenderType layer) {
        if (!ClientModels.enabled(block)) return super.getQuads(state, side, random, data, layer);
        if (side != null || (layer != null && layer != RenderType.cutoutMipped())) return List.of();
        var geometry = data.get(FOLIAGE);
        return geometry == null ? source.meshes.preview() : geometry;
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
        if (!ClientModels.enabled(block)) return super.getQuads(state, side, random);
        return getQuads(state, side, random, ModelData.EMPTY, null);
    }
}
