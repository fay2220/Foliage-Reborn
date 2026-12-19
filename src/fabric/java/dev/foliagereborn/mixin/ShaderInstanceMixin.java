package dev.foliagereborn.mixin;

import dev.foliagereborn.WindShader;
import net.minecraft.client.renderer.ShaderInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ShaderInstance.class)
abstract class ShaderInstanceMixin {
    @Unique private WindShader.Binding foliageReborn$binding;

    @Inject(method = {"apply", "method_34586"}, at = @At("RETURN"), remap = false)
    private void foliageReborn$apply(CallbackInfo ci) {
        ShaderInstance shader = (ShaderInstance) (Object) this;
        if (!shader.getName().equals("rendertype_cutout_mipped")) return;
        if (foliageReborn$binding == null) foliageReborn$binding = new WindShader.Binding();
        foliageReborn$binding.apply(shader.getId());
    }
}
