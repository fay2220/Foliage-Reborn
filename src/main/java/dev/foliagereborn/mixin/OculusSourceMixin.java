package dev.foliagereborn.mixin;

import dev.foliagereborn.WindShader;
import java.util.Optional;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.SodiumTerrainPipeline", remap = false)
abstract class OculusSourceMixin {
    @Shadow Optional<String> terrainCutoutVertex;
    @Shadow Optional<String> shadowVertex;

    @Inject(method = "patchShaders", at = @At("RETURN"))
    private void foliageReborn$contact(CallbackInfo ci) {
        if (terrainCutoutVertex.isEmpty() || shadowVertex.isEmpty()) return;
        String terrain = WindShader.injectPack(terrainCutoutVertex.get());
        String shadow = WindShader.injectPack(shadowVertex.get());
        // Never move only one pass.
        if (terrain.equals(terrainCutoutVertex.get()) || shadow.equals(shadowVertex.get())) return;
        terrainCutoutVertex = Optional.of(terrain);
        shadowVertex = Optional.of(shadow);
    }
}
