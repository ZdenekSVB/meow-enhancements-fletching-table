package dev.meow.fletching;

import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TooltipDisplay;

public final class QuiverItem extends Item {
    public QuiverItem(Properties properties) { super(properties); }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        var display = stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
        return display.shows(DataComponents.CONTAINER) ? Optional.of(Quiver.Preview.of(stack)) : Optional.empty();
    }
}
