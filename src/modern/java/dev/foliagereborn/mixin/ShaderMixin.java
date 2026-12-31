package dev.foliagereborn.mixin;

import dev.foliagereborn.WindShader;
import net.minecraft.client.renderer.ShaderManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ShaderManager.class)
abstract class ShaderMixin {
    @ModifyArg(method = "loadShader", index = 1, at = @At(value = "INVOKE",
            target = "Lcom/google/common/collect/ImmutableMap$Builder;put(Ljava/lang/Object;Ljava/lang/Object;)Lcom/google/common/collect/ImmutableMap$Builder;"))
    private static Object foliageReborn$source(Object source) {
        return WindShader.patch((String)source);
    }

    // RenderPearl resolves the includes after loading the individual stages.
    @ModifyArg(method = {"loadInclude", "lambda$listAllIncludes$0"}, index = 1, at = @At(value = "INVOKE",
            target = "Lcom/mojang/renderpearl/api/pipeline/ShaderSource$CachedIncludeSource;create(Lnet/minecraft/resources/Identifier;Ljava/lang/String;)Lcom/mojang/renderpearl/api/pipeline/ShaderSource$CachedIncludeSource;"))
    private static String foliageReborn$globals(String source) {
        return WindShader.extend(source);
    }
}
