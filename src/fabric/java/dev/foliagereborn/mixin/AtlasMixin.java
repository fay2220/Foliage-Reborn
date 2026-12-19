package dev.foliagereborn.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import dev.foliagereborn.*;

@Mixin(net.minecraft.client.resources.model.ModelManager.class)
abstract class AtlasMixin {
    @Inject(method = {"apply", "method_18179"}, at = @At("RETURN"), remap = false)
    private void foliageReborn$apply(CallbackInfo ci) {
        ClientModels.reload();
    }
}
