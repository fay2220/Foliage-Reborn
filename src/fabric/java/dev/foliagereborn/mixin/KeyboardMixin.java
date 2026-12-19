package dev.foliagereborn.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import dev.foliagereborn.*;

@Mixin(net.minecraft.client.KeyboardHandler.class)
abstract class KeyboardMixin {
    @Inject(method = {"keyPress", "method_1466"}, at = @At("HEAD"), remap = false)
    private void foliageReborn$keyPress(long window, int key, int scan, int action, int mods, CallbackInfo ci) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (action == 1 && key == org.lwjgl.glfw.GLFW.GLFW_KEY_F8 && mc.level != null && mc.screen == null)
            mc.setScreen(new FoliageScreen(null));
    }
}
