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
        var pockets = new SimpleContainer(cellCount()) {
            @Override public void setChanged() {
                if (inventory.player.level().isClientSide() || !QuiverMenu.this.stillValid(inventory.player)) return;
                Quiver.storeCells(opened, getItems());
                savedContents = opened.get(DataComponents.CONTAINER);
                inventory.setChanged();
            }
        };
        var initial = Quiver.cells(opened);
        for (int i = 0; i < cellCount(); i++) {
            if (i < initial.size()) pockets.getItems().set(i, initial.get(i));
            final int index = i;
            int columns = Math.min(4, cellCount());
            int col = i % columns;
            int groupGap = cellsPerPocket() > 1 && cellsPerPocket() < columns ? 2 : 0;
            int x = 80 + (2 * col + 1 - columns) * 12
                + groupGap * (2 * (col / cellsPerPocket()) - (columns - 1) / cellsPerPocket());
            addSlot(new Slot(pockets, i, x, 29 + (i / columns) * 24) {
                @Override public boolean mayPlace(ItemStack stack) {
                    if (!Quiver.isArrow(stack)) return false;
                    int first = pocketAtCell(index) * cellsPerPocket();
                    for (int j = first; j < first + cellsPerPocket(); j++) {
                        ItemStack other = pockets.getItem(j);
                        if (j != index && !other.isEmpty() && !ItemStack.isSameItemSameComponents(other, stack)) return false;
                    }
                    return true;
                }
                @Override public int getMaxStackSize() {
                    return Quiver.cellLimit(data.totalCapacity() / pocketCount(), index % cellsPerPocket());
                }
            });
        }
        addStandardInventorySlots(inventory, 8, 66 + extraHeight());
    }

    private int cellsPerPocket() { return Quiver.cellsPerPocket(data.totalCapacity() / pocketCount()); }
    public int cellCount() { return pocketCount() * cellsPerPocket(); }
    public int pocketAtCell(int index) { return index / cellsPerPocket(); }
    public int extraHeight() { return 24 * ((cellCount() - 1) / 4); }
    public int pocketCount() { return data.pocketCount(); }
    public int inventorySlot() { return data.inventorySlot(); }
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
        boolean moved = index < cellCount()
            ? moveItemStackTo(stack, cellCount(), slots.size(), true)
            : Quiver.isArrow(stack) && moveItemStackTo(stack, 0, cellCount(), false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
