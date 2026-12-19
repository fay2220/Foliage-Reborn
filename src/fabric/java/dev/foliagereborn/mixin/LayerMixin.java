package dev.foliagereborn.mixin;

import dev.foliagereborn.ClientModels;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemBlockRenderTypes.class)
abstract class LayerMixin {
    @Inject(method = {"getChunkRenderType", "method_23679"}, at = @At("HEAD"), cancellable = true, remap = false)
    private static void foliageReborn$layer(BlockState state, CallbackInfoReturnable<RenderType> ci) {
        if (ClientModels.supports(state)) ci.setReturnValue(RenderType.cutoutMipped());
    }
}
