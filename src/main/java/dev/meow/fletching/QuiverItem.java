package dev.meow.fletching;

import java.util.Optional;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public final class QuiverItem extends Item {
    private final int totalCapacity;

    public QuiverItem(Properties properties, int totalCapacity) {
        super(properties);
        this.totalCapacity = totalCapacity;
    }

    public int totalCapacity() { return totalCapacity; }

    @Override
    public boolean overrideStackedOnOther(ItemStack quiver, Slot slot, ClickAction action, Player player) {
        if (!slot.isActive()) return false;
        var ammo = slot.getItem();
        if (action == ClickAction.SECONDARY && ammo.isEmpty()) {
            var pockets = Quiver.contents(quiver);
            var selected = pockets.get(Quiver.selection(quiver, pockets));
            if (Quiver.isArrow(selected)) {
                int offered = Math.min(selected.getCount(), selected.getMaxStackSize());
                int accepted = offered - slot.safeInsert(selected.copyWithCount(offered)).getCount();
                if (accepted > 0) {
                    selected.shrink(accepted);
                    Quiver.store(quiver, pockets);
                    player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + player.getRandom().nextFloat() * 0.4F);
                }
            }
            return true;
        }
        if (action != ClickAction.PRIMARY || !Quiver.isArrow(ammo)) return false;
        var pockets = Quiver.contents(quiver);
        int count = Quiver.fillPockets(pockets, Quiver.slots(quiver), Quiver.capacity(quiver), ammo);
        if (count > 0) {
            var taken = slot.safeTake(count, count, player);
            if (!taken.isEmpty()) {
                // A custom slot can supply fewer items than requested.
                if (taken.getCount() != count || !ItemStack.isSameItemSameComponents(taken, ammo)) {
                    pockets = Quiver.contents(quiver);
                    Quiver.fillPockets(pockets, Quiver.slots(quiver), Quiver.capacity(quiver), taken);
                }
                Quiver.store(quiver, pockets);
            }
        }
        return true;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack quiver, ItemStack ammo, Slot slot, ClickAction action,
                                           Player player, SlotAccess cursor) {
        if (action != ClickAction.PRIMARY || !slot.isActive() || !Quiver.isArrow(ammo)) return false;
        if (slot.allowModification(player)) {
            var pockets = Quiver.contents(quiver);
            int count = Quiver.fillPockets(pockets, Quiver.slots(quiver), Quiver.capacity(quiver), ammo);
            if (count > 0) {
                Quiver.store(quiver, pockets);
                ammo.shrink(count);
                slot.setChanged();
            }
        }
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        return QuiverPaint.wash(context.getItemInHand(), context.getLevel(), context.getClickedPos())
            ? InteractionResult.SUCCESS : super.useOn(context);
    }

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
