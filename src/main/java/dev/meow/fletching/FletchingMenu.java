package dev.meow.fletching;

import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.slot.Slot;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import java.util.function.Predicate;

public final class FletchingMenu extends ScreenHandler {
    private static final int BASE = 0, FLINT = 1, FEATHER = 2, OUTPUT = 3;
    private static final int PLAYER_START = 4, HOTBAR_START = 31, PLAYER_END = 40;
    private final SimpleInventory table = new SimpleInventory(4);
    private final ScreenHandlerContext context;

    public FletchingMenu(int syncId, PlayerInventory inventory) {
        this(syncId, inventory, ScreenHandlerContext.EMPTY);
    }

    public FletchingMenu(int syncId, PlayerInventory inventory, ScreenHandlerContext context) {
        super(MeowFletching.MENU, syncId);
        this.context = context;
        tableSlot(BASE, 16, stack -> stack.isOf(Items.STICK) || ArrowParts.incomplete(stack) != null);
        tableSlot(FLINT, 46, FletchingBatch::isTip);
        tableSlot(FEATHER, 76, FletchingBatch::isFeather);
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
        addSlot(new Slot(table, index, x, 34) {
            @Override public boolean canInsert(ItemStack stack) { return accepts.test(stack); }
        });
    }

    public FletchingBatch recipe() {
        return FletchingBatch.match(table.getStack(BASE), table.getStack(FLINT), table.getStack(FEATHER));
    }

    public boolean hasOutputSpace(FletchingBatch recipe) {
        if (recipe == null) return false;
        ItemStack output = table.getStack(OUTPUT);
        ItemStack result = recipe.result();
        return output.isEmpty() || (ItemStack.areItemsAndComponentsEqual(output, result)
            && output.getCount() + result.getCount() <= result.getMaxCount());
    }

    @Override
    public boolean onButtonClick(PlayerEntity player, int id) {
        if (id != 0 || !canUse(player)) return false;
        FletchingBatch batch = recipe();
        if (!hasOutputSpace(batch)) return false;
        table.removeStack(BASE, batch.bases());
        table.removeStack(FLINT, batch.tips());
        table.removeStack(FEATHER, batch.feathers());
        ItemStack output = table.getStack(OUTPUT);
        if (output.isEmpty()) table.setStack(OUTPUT, batch.result());
        else output.increment(batch.count());
        table.markDirty();
        sendContentUpdates();
        context.run((world, pos) -> world.playSound(null, pos, SoundEvents.ENTITY_VILLAGER_WORK_FLETCHER,
            SoundCategory.BLOCKS, 0.6f, 1.0f));
        return true;
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack original = stack.copy();
        boolean moved;
        if (index < PLAYER_START) {
            moved = insertItem(stack, PLAYER_START, PLAYER_END, index == OUTPUT);
        } else {
            moved = insertItem(stack, BASE, OUTPUT, false);
            if (!moved) {
                moved = index < HOTBAR_START ? insertItem(stack, HOTBAR_START, PLAYER_END, false)
                    : insertItem(stack, PLAYER_START, HOTBAR_START, false);
            }
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        slot.onTakeItem(player, stack);
        return original;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return canUse(context, player, Blocks.FLETCHING_TABLE);
    }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        context.run((world, pos) -> dropInventory(player, table));
    }
}
