package dev.foliagereborn.mixin;

import dev.foliagereborn.ClientModels;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class TickMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void foliageReborn$tick(CallbackInfo ci) {
        ClientModels.tick((Minecraft)(Object)this);
    }
}
