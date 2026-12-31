package dev.foliagereborn.neo.mixin;

import dev.foliagereborn.WindShader;
import org.lwjgl.opengl.GL20;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.shader.DefaultShaderInterface", remap = false)
abstract class SodiumUniformMixin {
    @Unique private WindShader.Binding foliageReborn$binding;

    @Inject(method = "setupState", at = @At("RETURN"))
    private void foliageReborn$apply(CallbackInfo ci) {
        if (foliageReborn$binding == null) foliageReborn$binding = new WindShader.Binding();
        foliageReborn$binding.apply(GL20.glGetInteger(GL20.GL_CURRENT_PROGRAM));
    }
}
