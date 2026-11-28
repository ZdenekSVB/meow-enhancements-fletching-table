package dev.meow.fletching.mixin;

import dev.meow.fletching.RedstonePulse;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.SignalGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SignalGetter.class)
interface SignalGetterMixin {
    @Inject(method = "getSignal", at = @At("HEAD"), cancellable = true)
    private void meow$emitPulse(BlockPos pos, Direction direction, CallbackInfoReturnable<Integer> result) {
        if (RedstonePulse.isPowered((SignalGetter) this, pos)) result.setReturnValue(15);
    }

    @Inject(method = "hasNeighborSignal", at = @At("HEAD"), cancellable = true)
    private void meow$powerHitBlock(BlockPos pos, CallbackInfoReturnable<Boolean> result) {
        if (RedstonePulse.isPowered((SignalGetter) this, pos)) result.setReturnValue(true);
    }

    @Inject(method = "getBestNeighborSignal", at = @At("HEAD"), cancellable = true)
    private void meow$powerHitCircuit(BlockPos pos, CallbackInfoReturnable<Integer> result) {
        if (RedstonePulse.isPowered((SignalGetter) this, pos)) result.setReturnValue(15);
    }
}
