package dev.meow.fletching.mixin;

import dev.meow.fletching.ArrowGrindstone;
import dev.meow.fletching.MeowFletching;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GrindstoneMenu.class)
abstract class GrindstoneMenuMixin {
    @Shadow private ItemStack removeNonCursesFrom(ItemStack stack) { throw new AssertionError(); }

    @Inject(method = "computeResult", at = @At("HEAD"), cancellable = true)
    private void meow$disenchantArrow(ItemStack first, ItemStack second, CallbackInfoReturnable<ItemStack> result) {
        if (!ArrowGrindstone.attuned(first) && !ArrowGrindstone.attuned(second)) return;
        var arrow = first.isEmpty() ? second : first;
        if ((!first.isEmpty() && !second.isEmpty()) || arrow.getCount() != 1) {
            result.setReturnValue(ItemStack.EMPTY);
            return;
        }
        var clean = arrow.copy();
        clean.remove(MeowFletching.ATTUNED);
        clean.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
        result.setReturnValue(removeNonCursesFrom(clean));
    }
}
