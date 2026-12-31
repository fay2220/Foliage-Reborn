package dev.foliagereborn.neo.mixin;

import dev.foliagereborn.WindShader;
import java.util.LinkedHashMap;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.programs.SodiumPrograms", remap = false)
abstract class IrisSourceMixin {
    // Iris transforms terrain and shadow passes separately. Never mutate its cached map.
    @Inject(method = "transformShaders", at = @At("RETURN"), cancellable = true)
    private void foliageReborn$source(CallbackInfoReturnable<Map<?, String>> ci) {
        var shaders = ci.getReturnValue();
        if (shaders == null) return;
        for (var entry : shaders.entrySet()) {
            if (!(entry.getKey() instanceof Enum<?> stage) || !stage.name().equals("VERTEX")) continue;
            String source = entry.getValue();
            String modified = WindShader.injectPack(source);
            if (modified != source) {
                var copy = new LinkedHashMap<Object, String>(shaders);
                copy.put(stage, modified);
                ci.setReturnValue(copy);
            }
            return;
        }
    }
}
