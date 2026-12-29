package dev.foliagereborn.mixin;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import dev.foliagereborn.WindShader;
import java.nio.ByteBuffer;
import net.minecraft.client.renderer.GlobalSettingsUniform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(GlobalSettingsUniform.class)
abstract class GlobalsMixin {
    @Redirect(method = "<clinit>", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/buffers/Std140SizeCalculator;get()I"))
    private static int foliageReborn$size(Std140SizeCalculator calc) {
        return ((calc.get() + 15) & ~15) + WindShader.EXTRA;
    }

    @Redirect(method = "update", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/buffers/Std140Builder;get()Ljava/nio/ByteBuffer;"))
    private ByteBuffer foliageReborn$write(Std140Builder builder) {
        return WindShader.upload(builder.get());
    }
}
