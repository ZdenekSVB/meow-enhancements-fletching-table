package dev.meow.fletching;

import java.util.function.Predicate;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

public final class FletchingMenu extends AbstractContainerMenu {
    public static final int ARROWS_TAB = 0, QUIVERS_TAB = 1;
    public static final int SET_SINGLE = 2, SET_DIVIDED = 3;
    public static final int HOLDER = 40, FIRST_POCKET = HOLDER + 1;
    private final DataSlot tab = DataSlot.standalone();
    static final int TIP = 0, SHAFT = 1, FEATHER = 2, OUTPUT = 3;
    private static final int PLAYER_START = 4, HOTBAR_START = 31, PLAYER_END = 40;
    private final SimpleContainer inputs = new SimpleContainer(3) {
        @Override
        public void setChanged() {
            super.setChanged();
            FletchingBatch batch = recipe();
            result.setItem(0, batch == null ? ItemStack.EMPTY : batch.result());
        }
    };
    private final ResultContainer result = new ResultContainer();
    private final ContainerLevelAccess context;

    private final SimpleContainer holder = new SimpleContainer(1) {
        @Override public void setChanged() { refreshPockets(); }
    };
    private final SimpleContainer pockets = new SimpleContainer(Quiver.POCKETS) {
        @Override public void setChanged() {
            if (Quiver.isQuiver(quiver())) Quiver.store(quiver(), getItems());
        }
    };

    public FletchingMenu(int syncId, Inventory inventory) {
        this(syncId, inventory, ContainerLevelAccess.NULL);
    }

    public FletchingMenu(int syncId, Inventory inventory, ContainerLevelAccess context) {
        super(MeowFletching.MENU, syncId);
        this.context = context;
        addDataSlot(tab);
        inputSlot(TIP, 14, "tip", FletchingBatch::isTip);
        inputSlot(SHAFT, 48, "shaft", stack -> stack.getItem() == Items.STICK || ArrowParts.incomplete(stack) != null);
        inputSlot(FEATHER, 82, "feather", FletchingBatch::isFeather);
        addSlot(new Slot(result, 0, 143, 49) {
            @Override public boolean isActive() { return !quiversTab(); }
            @Override public boolean mayPickup(Player player) { return isActive(); }
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean isFake() { return true; }

            @Override
            public void onTake(Player player, ItemStack stack) {
                FletchingBatch batch = recipe();
                if (batch == null) return;
                inputs.removeItem(TIP, batch.tips());
                inputs.removeItem(SHAFT, batch.bases());
                inputs.removeItem(FEATHER, batch.feathers());
                batch.result().onCraftedBy(player, batch.count());
                context.execute((world, pos) -> world.playSound(null, pos, SoundEvents.VILLAGER_WORK_FLETCHER,
                    SoundSource.BLOCKS, 0.6f, 1.0f));
            }
        });
        addStandardInventorySlots(inventory, 8, 112);
        addSlot(new Slot(holder, 0, 16, 49) {
            @Override public boolean isActive() { return quiversTab(); }
            @Override public boolean mayPickup(Player player) { return isActive(); }
            @Override public boolean mayPlace(ItemStack stack) { return isActive() && Quiver.isQuiver(stack); }
        });
        for (int i = 0; i < Quiver.POCKETS; i++) {
            addSlot(new Slot(pockets, i, 79 + 24 * i, 49) {
                @Override public boolean isActive() {
                    return quiversTab() && Quiver.isQuiver(quiver()) && getContainerSlot() < Quiver.slots(quiver());
                }
                @Override public boolean mayPickup(Player player) { return isActive(); }
                @Override public boolean mayPlace(ItemStack stack) { return isActive() && Quiver.isArrow(stack); }
                @Override public int getMaxStackSize() { return Quiver.capacity(quiver()); }
            });
        }
    }

    public boolean quiversTab() { return tab.get() == QUIVERS_TAB; }
    public ItemStack quiver() { return holder.getItem(0); }

    private void refreshPockets() {
        var contents = Quiver.contents(quiver());
        for (int i = 0; i < contents.size(); i++) pockets.getItems().set(i, contents.get(i));
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == ARROWS_TAB || id == QUIVERS_TAB) {
            tab.set(id);
            return true;
        }
        if (!quiversTab() || !Quiver.isQuiver(quiver()) || (id != SET_SINGLE && id != SET_DIVIDED)) return false;
        if ((id == SET_SINGLE) == (Quiver.slots(quiver()) == 1)) return false;
        var repacked = Quiver.repack(quiver());
        if (repacked == null) return false;
        Quiver.store(quiver(), repacked);
        quiver().set(MeowFletching.POCKET, id == SET_SINGLE ? Quiver.SINGLE : 0);
        refreshPockets();
        return true;
    }

    @Override
    public void clicked(int index, int button, ContainerInput action, Player player) {
        if (index >= 0 && index < slots.size() && !getSlot(index).isActive()) return;
        super.clicked(index, button, action, player);
    }

    private void inputSlot(int index, int x, String silhouette, Predicate<ItemStack> accepts) {
        Identifier icon = Identifier.fromNamespaceAndPath(MeowFletching.ID, "container/fletching/" + silhouette);
        addSlot(new Slot(inputs, index, x, 49) {
            @Override public boolean isActive() { return !quiversTab(); }
            @Override public boolean mayPickup(Player player) { return isActive(); }
            @Override public boolean mayPlace(ItemStack stack) { return isActive() && accepts.test(stack); }
            @Override public Identifier getNoItemIcon() { return icon; }
        });
    }

    private FletchingBatch recipe() {
        return FletchingBatch.match(inputs.getItem(SHAFT), inputs.getItem(TIP), inputs.getItem(FEATHER));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.isActive() || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved;
        if (index < PLAYER_START || index >= HOLDER) {
            moved = moveItemStackTo(stack, PLAYER_START, PLAYER_END, index == OUTPUT);
        } else {
            if (!quiversTab()) moved = moveItemStackTo(stack, TIP, OUTPUT, false);
            else if (Quiver.isQuiver(stack)) moved = moveItemStackTo(stack, HOLDER, HOLDER + 1, false);
            else moved = Quiver.isQuiver(quiver()) && Quiver.isArrow(stack)
                && moveItemStackTo(stack, FIRST_POCKET, FIRST_POCKET + Quiver.slots(quiver()), false);
            if (!moved) {
                moved = index < HOTBAR_START ? moveItemStackTo(stack, HOTBAR_START, PLAYER_END, false)
                    : moveItemStackTo(stack, PLAYER_START, HOTBAR_START, false);
            }
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        // A vanilla crafting table drops the rest of a paid batch if only part fits.
        if (index == OUTPUT && !stack.isEmpty()) player.drop(stack, false, Prediction.PREDICTED);
        return original;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.isActive() && slot.container != result && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(context, player, Blocks.FLETCHING_TABLE);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        context.execute((world, pos) -> {
            clearContainer(player, inputs);
            clearContainer(player, holder);
        });
        result.clearContent();
    }
}
