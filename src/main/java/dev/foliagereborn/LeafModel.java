package dev.foliagereborn;

import java.util.List;
import java.util.Set;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;

/** Keep transforms and particles from the original model. Replace all in-world geometry. */
final class LeafModel extends BakedModelWrapper<BakedModel> {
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
        return LeafGeometry.build(level, pos, state, source.meshes, overlap, ClientModels::enabled);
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
