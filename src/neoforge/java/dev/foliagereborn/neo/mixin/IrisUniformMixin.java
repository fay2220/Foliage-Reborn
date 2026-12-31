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
@Mixin(targets = "net.irisshaders.iris.pipeline.programs.SodiumShader", remap = false)
abstract class IrisUniformMixin {
    @Unique private WindShader.Binding foliageReborn$packBinding;

    @Inject(method = "setupState", at = @At("RETURN"))
    private void foliageReborn$apply(CallbackInfo ci) {
        if (foliageReborn$packBinding == null) foliageReborn$packBinding = new WindShader.Binding();
        foliageReborn$packBinding.apply(GL20.glGetInteger(GL20.GL_CURRENT_PROGRAM), true);
    }
}
