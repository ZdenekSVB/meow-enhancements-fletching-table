package dev.meow.fletching.mixin;

import dev.meow.fletching.MeowFletching;
import dev.meow.fletching.Quiver;
import dev.meow.fletching.QuiverPaint;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.InsideBlockEffectType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LayeredCauldronBlock.class)
abstract class QuiverCauldronMixin {
    @Inject(method = "entityInside", at = @At("TAIL"))
    private void meow$washDroppedQuiver(BlockState state, Level level, BlockPos pos, Entity entity,
                                        InsideBlockEffectApplier effects, boolean moved, CallbackInfo ci) {
        if (!(level instanceof ServerLevel server) || !state.is(Blocks.WATER_CAULDRON)
            || !(entity instanceof ItemEntity item) || !Quiver.isQuiver(item.getItem())
            || !item.getItem().has(MeowFletching.QUIVER_PAINT)) return;
        var cauldron = pos.immutable();
        effects.runAfter(InsideBlockEffectType.EXTINGUISH, ignored -> {
            var washed = item.getItem().copy();
            if (QuiverPaint.wash(washed, server, cauldron)) item.setItem(washed);
        });
    }
}
