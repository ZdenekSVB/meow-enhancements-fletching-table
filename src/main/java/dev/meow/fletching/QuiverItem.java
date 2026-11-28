package dev.meow.fletching;

import java.util.Optional;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

public final class QuiverItem extends Item {
    private final int totalCapacity;

    public QuiverItem(Properties properties, int totalCapacity) {
        super(properties);
        this.totalCapacity = totalCapacity;
    }

    public int totalCapacity() { return totalCapacity; }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            var quiver = player.getItemInHand(hand);
            int slot = hand == InteractionHand.OFF_HAND ? Inventory.SLOT_OFFHAND : player.getInventory().getSelectedSlot();
            var data = new QuiverMenu.OpeningData(slot, Quiver.slots(quiver), totalCapacity);
            player.openMenu(new ExtendedMenuProvider<QuiverMenu.OpeningData>() {
                @Override public Component getDisplayName() { return quiver.getHoverName(); }
                @Override public QuiverMenu.OpeningData getScreenOpeningData(ServerPlayer user) { return data; }
                @Override public QuiverMenu createMenu(int id, Inventory inventory, Player user) {
                    return new QuiverMenu(id, inventory, data);
                }
            });
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        var display = stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
        return display.shows(DataComponents.CONTAINER) ? Optional.of(Quiver.Preview.of(stack)) : Optional.empty();
    }
}
