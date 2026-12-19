package dev.foliagereborn.mixin;

import dev.foliagereborn.WindShader;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.gl.shader.ShaderLoader", remap = false)
abstract class EmbeddiumSourceMixin {
    @Inject(method = "getShaderSource", at = @At("RETURN"), cancellable = true)
    private static void foliageReborn$vertexSource(ResourceLocation id, CallbackInfoReturnable<String> ci) {
        if (id.getNamespace().equals("sodium") && id.getPath().equals("blocks/block_layer_opaque.vsh")) {
            ci.setReturnValue(WindShader.inject(ci.getReturnValue(), true));
        }
    }
}
