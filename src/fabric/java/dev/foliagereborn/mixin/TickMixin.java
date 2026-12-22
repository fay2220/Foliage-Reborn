package dev.foliagereborn.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import dev.foliagereborn.*;

@Mixin(net.minecraft.client.Minecraft.class)
abstract class TickMixin {
    @Inject(method = {"tick", "method_1574"}, at = @At("TAIL"), remap = false)
    private void foliageReborn$tick(CallbackInfo ci) {
        WindShader.checkBinding();
        ClientContacts.tick();
        ClientLod.tick();
        RainDrips.tick();
    }
}
