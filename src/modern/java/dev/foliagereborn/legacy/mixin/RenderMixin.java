package dev.foliagereborn.mixin;

import dev.foliagereborn.QuadLayout;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import com.mojang.blaze3d.vertex.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelBlockRenderer.class)
abstract class RenderMixin {
    @Inject(method = "tesselateBlock", at = @At("HEAD"), cancellable = true)
    private void foliageReborn$render(BlockAndTintGetter level, java.util.List<?> parts, BlockState state,
            BlockPos pos, PoseStack stack, VertexConsumer out, boolean checkSides, int overlay, CallbackInfo ci) {
        if (QuadLayout.render(level, pos, state, stack, out, overlay)) ci.cancel();
    }
}
