package dev.meow.fletching.mixin;

import dev.meow.fletching.ArrowGrindstone;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = {"net.minecraft.world.inventory.GrindstoneMenu$2", "net.minecraft.world.inventory.GrindstoneMenu$3"})
abstract class GrindstoneInputMixin {
    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void meow$acceptAttunement(ItemStack stack, CallbackInfoReturnable<Boolean> result) {
        if (ArrowGrindstone.attuned(stack)) result.setReturnValue(true);
    }
}
