package dev.meow.fletching.mixin;

import dev.meow.fletching.FletchingMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class FletchingTableMixin {
    @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
    private void meow$open(Level world, Player player, BlockHitResult hit,
                           CallbackInfoReturnable<InteractionResult> callback) {
        BlockState state = (BlockState) (Object) this;
        if (!state.is(Blocks.FLETCHING_TABLE)) return;
        BlockPos pos = hit.getBlockPos();
        if (!world.isClientSide()) {
            dev.meow.fletching.BlueprintShelf.refundLegacyPatterns(player);
            player.openMenu(new SimpleMenuProvider(
                (id, inventory, user) -> new FletchingMenu(id, inventory, ContainerLevelAccess.create(world, pos)),
                state.getBlock().getName()));
        }
        callback.setReturnValue(InteractionResult.SUCCESS);
    }
}
