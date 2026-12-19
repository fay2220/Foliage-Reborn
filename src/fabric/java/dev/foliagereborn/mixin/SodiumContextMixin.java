package dev.foliagereborn.mixin;

import dev.foliagereborn.ClientModels;
import dev.foliagereborn.LeafModel;
import me.jellysquid.mods.sodium.client.world.WorldSlice;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sodium 0.5 uses its own chunk renderer and never calls the vanilla terrain hook. */
@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderContext", remap = false)
abstract class SodiumContextMixin {
    @Shadow @Final private WorldSlice world;
    @Shadow private BakedModel model;

    @Inject(method = "update", at = @At("RETURN"), remap = false)
    private void foliageReborn$geometry(BlockPos pos, BlockPos origin, BlockState state,
            BakedModel original, long seed, CallbackInfo ci) {
        if (!ClientModels.supports(state)) return;
        var leaf = LeafModel.create(world, pos, state, original);
        if (leaf != null) model = leaf;
    }
}
