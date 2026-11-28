package dev.meow.fletching.mixin;

import dev.meow.fletching.FletchingMenu;
import net.minecraft.block.BlockState;
import net.minecraft.block.FletchingTableBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FletchingTableBlock.class)
abstract class FletchingTableMixin {
    @Inject(method = "onUse", at = @At("HEAD"), cancellable = true)
    private void meow$open(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit,
                           CallbackInfoReturnable<ActionResult> callback) {
        if (!world.isClient) {
            player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (id, inventory, user) -> new FletchingMenu(id, inventory, ScreenHandlerContext.create(world, pos)),
                state.getBlock().getName()));
        }
        callback.setReturnValue(ActionResult.success(world.isClient));
    }
}
