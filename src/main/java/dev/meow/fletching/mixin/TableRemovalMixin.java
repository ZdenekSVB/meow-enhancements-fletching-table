package dev.meow.fletching.mixin;

import dev.meow.fletching.BlueprintShelf;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
abstract class TableRemovalMixin {
    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void meow$removeShelf(BlockPos pos, BlockState state, int flags, CallbackInfoReturnable<BlockState> ci) {
        var previous = ci.getReturnValue();
        var chunk = (LevelChunk) (Object) this;
        if (previous != null && previous.is(Blocks.FLETCHING_TABLE) && !state.is(Blocks.FLETCHING_TABLE)
            && !chunk.getLevel().isClientSide()) BlueprintShelf.remove(chunk, pos);
    }
}
