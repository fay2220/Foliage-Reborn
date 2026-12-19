package dev.foliagereborn.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import dev.foliagereborn.*;

@Mixin(net.minecraft.client.renderer.LevelRenderer.class)
abstract class LevelMixin {
    @Inject(method = {"renderLevel", "method_22710"}, at = @At("HEAD"), remap = false)
    private void foliageReborn$renderLevel(CallbackInfo ci) {
        WindShader.stage(true);
    }

    @Inject(method = {"renderLevel", "method_22710"}, at = @At("RETURN"), remap = false)
    private void foliageReborn$endLevel(CallbackInfo ci) {
        WindShader.stage(false);
    }
}
