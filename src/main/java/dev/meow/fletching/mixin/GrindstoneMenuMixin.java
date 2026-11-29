package dev.meow.fletching.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.meow.fletching.ArrowGrindstone;
import dev.meow.fletching.MeowFletching;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GrindstoneMenu.class)
abstract class GrindstoneMenuMixin {
    @Shadow @Final private Container repairSlots;
    @Shadow private ItemStack removeNonCursesFrom(ItemStack stack) { throw new AssertionError(); }

    @Inject(method = "computeResult", at = @At("HEAD"), cancellable = true)
    private void meow$disenchantArrow(ItemStack first, ItemStack second, CallbackInfoReturnable<ItemStack> result) {
        if (!ArrowGrindstone.attuned(first) && !ArrowGrindstone.attuned(second)) return;
        var arrow = first.isEmpty() ? second : first;
        if (!first.isEmpty() && !second.isEmpty() || arrow.getCount() > arrow.getMaxStackSize()) {
            result.setReturnValue(ItemStack.EMPTY);
            return;
        }
        var clean = arrow.copy();
        clean.remove(MeowFletching.ATTUNED);
        clean.remove(MeowFletching.ATTUNEMENT_REFUND);
        clean.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
        result.setReturnValue(removeNonCursesFrom(clean));
    }

    @WrapOperation(method = "quickMoveStack", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/inventory/Slot;onTake(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V"))
    private void meow$payForTransferredArrows(Slot slot, Player player, ItemStack remainder, Operation<Void> take) {
        if (slot.index == GrindstoneMenu.RESULT_SLOT && !remainder.isEmpty()) {
            int input = repairSlots.getItem(GrindstoneMenu.INPUT_SLOT).isEmpty()
                ? GrindstoneMenu.ADDITIONAL_SLOT : GrindstoneMenu.INPUT_SLOT;
            var source = repairSlots.getItem(input);
            if (ArrowGrindstone.attuned(source)) {
                // Vanilla passes the untransferred output here and clears both inputs in onTake.
                var unprocessed = source.split(remainder.getCount());
                take.call(slot, player, remainder);
                repairSlots.setItem(input, unprocessed);
                return;
            }
        }
        take.call(slot, player, remainder);
    }
}
