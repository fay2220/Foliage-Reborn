package dev.foliagereborn.mixin;

import dev.foliagereborn.RainDrips;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LeavesBlock.class)
abstract class LeafRainMixin {
    // The base method only spawns blue rain drips in 1.20.1 and 1.21.1.
    // Cherry petals run in the subclass after the call to super.
    @Inject(method = {"animateTick", "m_214162_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void foliageReborn$rain(BlockState state, Level level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (RainDrips.hasCanopy(state)) ci.cancel();
    }
}
