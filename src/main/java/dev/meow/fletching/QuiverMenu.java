package dev.meow.fletching;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

public final class QuiverMenu extends AbstractContainerMenu {
    public record OpeningData(int inventorySlot, int pocketCount, int totalCapacity) {
        static final StreamCodec<ByteBuf, OpeningData> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, OpeningData::inventorySlot,
            ByteBufCodecs.VAR_INT, OpeningData::pocketCount,
            ByteBufCodecs.VAR_INT, OpeningData::totalCapacity, OpeningData::new);
    }

    private final Inventory inventory;
    private final OpeningData data;
    private final ItemStack opened;
    private ItemContainerContents savedContents;

    public QuiverMenu(int id, Inventory inventory, OpeningData data) {
        super(MeowFletching.QUIVER_MENU, id);
        this.inventory = inventory;
        this.data = data;
        opened = inventory.getItem(data.inventorySlot());
        savedContents = opened.get(DataComponents.CONTAINER);
        int capacity = data.totalCapacity() / pocketCount();
        // Only the menu aggregates counts. The item component still stores legal inventory stacks.
        var pockets = new SimpleContainer(pocketCount()) {
            @Override public int getMaxStackSize(ItemStack stack) { return Quiver.pocketLimit(capacity, stack); }

            @Override public void setChanged() {
                if (inventory.player.level().isClientSide() || !QuiverMenu.this.stillValid(inventory.player)) return;
                Quiver.store(opened, getItems());
                savedContents = opened.get(DataComponents.CONTAINER);
                inventory.setChanged();
            }
        };
        var initial = Quiver.contents(opened);
        int columns = Math.min(4, pocketCount());
        for (int i = 0; i < pocketCount(); i++) {
            if (i < initial.size()) pockets.getItems().set(i, initial.get(i));
            int x = 80 + (2 * (i % columns) + 1 - columns) * 12;
            addSlot(new Slot(pockets, i, x, 29 + (i / columns) * 24, Slot.Section.CONTAINER) {
                @Override public boolean mayPlace(ItemStack stack) { return Quiver.isArrow(stack); }
                @Override public int getMaxStackSize() { return capacity; }
                @Override public int getMaxStackSize(ItemStack stack) { return pockets.getMaxStackSize(stack); }
                @Override public ItemStack remove(int amount) {
                    return super.remove(Math.min(amount, getItem().getMaxStackSize()));
                }
            });
        }
        addStandardInventorySlots(inventory, 8, 66 + extraHeight());
    }

    public int extraHeight() { return 24 * ((pocketCount() - 1) / 4); }
    public int pocketCount() { return data.pocketCount(); }
    public int inventorySlot() { return data.inventorySlot(); }
    public PocketOrder pocketOrder() { return Quiver.order(inventory.getItem(data.inventorySlot())); }
    public int selectedPocket() { return Quiver.selection(inventory.getItem(data.inventorySlot())); }

    private boolean isOpenQuiverSlot(Slot slot) {
        return slot.container == inventory && slot.getContainerSlot() == data.inventorySlot();
    }

    @Override
    public boolean stillValid(Player player) {
        if (player.level().isClientSide()) return true;
        return player == inventory.player && player.isAlive() && inventory.getItem(data.inventorySlot()) == opened
            && Quiver.isQuiver(opened) && Quiver.slots(opened) == pocketCount()
            && opened.get(DataComponents.CONTAINER) == savedContents;
    }

    @Override
    public void clicked(int index, int button, ContainerInput action, Player player) {
        if (!stillValid(player) || index >= slots.size() || (index >= 0 && isOpenQuiverSlot(getSlot(index)))) return;
        if (action == ContainerInput.SWAP && button == data.inventorySlot()) return;
        if (index >= 0 && index < pocketCount()) {
            var slot = getSlot(index);
            var ammo = slot.getItem();
            // Vanilla swaps entire stacks by reference. Never move an oversized pocket onto the cursor or hotbar.
            if (ammo.getCount() > ammo.getMaxStackSize()) {
                if (action == ContainerInput.PICKUP && slot.mayPlace(getCarried())
                    && !ItemStack.isSameItemSameComponents(ammo, getCarried())) return;
                if (action == ContainerInput.SWAP && (Inventory.isHotbarSlot(button) || button == Inventory.SLOT_OFFHAND)) {
                    var hotbar = inventory.getItem(button);
                    if (hotbar.isEmpty()) inventory.setItem(button, slot.safeTake(ammo.getMaxStackSize(), Integer.MAX_VALUE, player));
                    else if (ItemStack.isSameItemSameComponents(ammo, hotbar)) slot.safeInsert(hotbar);
                    return;
                }
            }
        }
        super.clicked(index, button, action, player);
    }

    @Override
    public boolean canDragTo(Slot slot) { return !isOpenQuiverSlot(slot) && super.canDragTo(slot); }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return !isOpenQuiverSlot(slot) && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = getSlot(index);
        if (!stillValid(player) || isOpenQuiverSlot(slot) || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index < pocketCount()
            ? moveItemStackTo(stack, pocketCount(), slots.size(), true)
            : Quiver.isArrow(stack) && moveItemStackTo(stack, 0, pocketCount(), false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
