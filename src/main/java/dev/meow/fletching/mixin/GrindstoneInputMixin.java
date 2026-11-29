package dev.meow.fletching.mixin;

import dev.meow.fletching.ArrowGrindstone;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = {"net.minecraft.world.inventory.GrindstoneMenu$2", "net.minecraft.world.inventory.GrindstoneMenu$3"})
abstract class GrindstoneInputMixin extends Slot {
    private GrindstoneInputMixin(Container container, int index, int x, int y) { super(container, index, x, y); }

    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void meow$acceptAttunement(ItemStack stack, CallbackInfoReturnable<Boolean> result) {
        if (ArrowGrindstone.attuned(stack)) result.setReturnValue(true);
    }

    @Override public int getMaxStackSize(ItemStack stack) {
        return ArrowGrindstone.attuned(stack) ? 1 : super.getMaxStackSize(stack);
    }
}
