package dev.foliagereborn.mixin;

import dev.foliagereborn.QuadLayout;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelBlockRenderer.class)
abstract class RenderMixin {
    // Forge adds a ModelData parameter. Use its overload only, so forwarding calls render once.
    @Inject(method = "tesselateBlock(Lnet/minecraft/client/renderer/block/BlockQuadOutput;FFFLnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/client/renderer/block/dispatch/BlockStateModel;JLnet/minecraftforge/client/model/data/ModelData;)V",
            at = @At("HEAD"), cancellable = true)
    private void foliageReborn$render(net.minecraft.client.renderer.block.BlockQuadOutput out,
            float x, float y, float z, net.minecraft.client.renderer.block.BlockAndTintGetter level, BlockPos pos,
            BlockState state, net.minecraft.client.renderer.block.dispatch.BlockStateModel model,
            long seed, @Coerce Object data, CallbackInfo ci) {
        if (QuadLayout.render(out, x, y, z, level, pos, state)) ci.cancel();
    }
}
