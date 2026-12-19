package dev.foliagereborn.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.foliagereborn.LeafModel;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

@Mixin(ModelBlockRenderer.class)
abstract class TerrainMixin {
    @Inject(method = {"tesselateBlock", "method_3374"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void foliageReborn$render(BlockAndTintGetter level, BakedModel model, BlockState state, BlockPos pos,
            PoseStack pose, VertexConsumer consumer, boolean checkSides, RandomSource random, long seed,
            int overlay, CallbackInfo ci) {
        var leaf = LeafModel.create(level, pos, state, model);
        if (leaf == null) return;
        ((ModelBlockRenderer) (Object) this).tesselateWithoutAO(level, leaf, state, pos, pose, consumer,
                checkSides, random, seed, overlay);
        ci.cancel();
    }
}
