package dev.foliagereborn.mixin;

import dev.foliagereborn.RainDrips;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.ParticleUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LeavesBlock.class)
abstract class LeafRainMixin {
    private static final String DRIP_ARGS = "(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/particles/ParticleOptions;)V";

    // Official runtime names and the Fabric intermediary production name.
    @Redirect(method = "animateTick", remap = false, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/ParticleUtils;spawnParticleBelow" + DRIP_ARGS))
    private void foliageReborn$rain(Level level, BlockPos pos, RandomSource random, ParticleOptions particle) {
        if (particle != ParticleTypes.DRIPPING_WATER || !RainDrips.hasCanopy(level.getBlockState(pos))) {
            ParticleUtils.spawnParticleBelow(level, pos, random, particle);
        }
    }

    @Redirect(method = "method_9496", remap = false, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/class_5945;method_49099(Lnet/minecraft/class_1937;Lnet/minecraft/class_2338;Lnet/minecraft/class_5819;Lnet/minecraft/class_2394;)V"))
    private void foliageReborn$rainIntermediary(Level level, BlockPos pos, RandomSource random, ParticleOptions particle) {
        foliageReborn$rain(level, pos, random, particle);
    }
}
