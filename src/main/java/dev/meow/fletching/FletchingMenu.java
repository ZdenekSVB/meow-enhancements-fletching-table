package dev.meow.fletching;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import java.util.function.Predicate;

public final class FletchingMenu extends AbstractContainerMenu {
    private static final int BASE = 0, FLINT = 1, FEATHER = 2, OUTPUT = 3;
    private static final int PLAYER_START = 4, HOTBAR_START = 31, PLAYER_END = 40;
    private final SimpleContainer table = new SimpleContainer(4);
    private final ContainerLevelAccess context;

    public FletchingMenu(int syncId, Inventory inventory) {
        this(syncId, inventory, ContainerLevelAccess.NULL);
    }

    public FletchingMenu(int syncId, Inventory inventory, ContainerLevelAccess context) {
        super(MeowFletching.MENU, syncId);
        this.context = context;
        tableSlot(BASE, 14, stack -> (stack.getItem() == Items.STICK) || ArrowParts.incomplete(stack) != null);
        tableSlot(FLINT, 48, FletchingBatch::isTip);
        tableSlot(FEATHER, 83, FletchingBatch::isFeather);
        tableSlot(OUTPUT, 143, stack -> false);

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 102 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 160));
        }
    }

    private void tableSlot(int index, int x, Predicate<ItemStack> accepts) {
        addSlot(new Slot(table, index, x, 38) {
            @Override public boolean mayPlace(ItemStack stack) { return accepts.test(stack); }
        });
    }

    public FletchingBatch recipe() {
        return FletchingBatch.match(table.getItem(BASE), table.getItem(FLINT), table.getItem(FEATHER));
    }

    public boolean hasOutputSpace(FletchingBatch recipe) {
        if (recipe == null) return false;
        ItemStack output = table.getItem(OUTPUT);
        ItemStack result = recipe.result();
        return output.isEmpty() || (ItemStack.isSameItemSameComponents(output, result)
            && output.getCount() + result.getCount() <= result.getMaxStackSize());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != 0 || !stillValid(player)) return false;
        FletchingBatch batch = recipe();
        if (!hasOutputSpace(batch)) return false;
        table.removeItem(BASE, batch.bases());
        table.removeItem(FLINT, batch.tips());
        table.removeItem(FEATHER, batch.feathers());
        ItemStack output = table.getItem(OUTPUT);
        if (output.isEmpty()) table.setItem(OUTPUT, batch.result());
        else output.grow(batch.count());
        table.setChanged();
        broadcastChanges();
        context.execute((world, pos) -> world.playSound(null, pos, SoundEvents.VILLAGER_WORK_FLETCHER,
            SoundSource.BLOCKS, 0.6f, 1.0f));
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved;
        if (index < PLAYER_START) {
            moved = moveItemStackTo(stack, PLAYER_START, PLAYER_END, index == OUTPUT);
        } else {
            moved = moveItemStackTo(stack, BASE, OUTPUT, false);
            if (!moved) {
                moved = index < HOTBAR_START ? moveItemStackTo(stack, HOTBAR_START, PLAYER_END, false)
                    : moveItemStackTo(stack, PLAYER_START, HOTBAR_START, false);
            }
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(context, player, Blocks.FLETCHING_TABLE);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        context.execute((world, pos) -> clearContainer(player, table));
    }
}
