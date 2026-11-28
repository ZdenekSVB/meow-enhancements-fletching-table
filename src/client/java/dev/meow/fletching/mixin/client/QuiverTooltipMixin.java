package dev.meow.fletching.mixin.client;

import dev.meow.fletching.Quiver;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TooltipDisplay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ItemStack.class)
abstract class QuiverTooltipMixin {
    @ModifyVariable(method = "addDetailsToTooltip", at = @At("HEAD"), argsOnly = true)
    private TooltipDisplay meow$hideQuiverContentsText(TooltipDisplay display) {
        if (Quiver.isQuiver((ItemStack) (Object) this)) {
            return display.withHidden(DataComponents.CONTAINER, true);
        }
        return display;
    }
}
