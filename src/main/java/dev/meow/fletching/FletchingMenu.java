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
    public static final int FIRST_LAYOUT = 2;
    public static final int FIRST_ORDER = FIRST_LAYOUT + Quiver.POCKETS;
    public static final int FIRST_SHAPE = FIRST_ORDER + PocketOrder.values().length;
    public static final int BLUEPRINTS_TAB = FIRST_SHAPE + HeadShape.values().length;
    public static final int HOLDER = 40, UPGRADE_SLOT = HOLDER + 1, FIRST_PATTERN_SLOT = UPGRADE_SLOT + 1;
    public static final int INLAYS_TAB = BLUEPRINTS_TAB + 1;
    public static final int INLAY_ARROW = FIRST_PATTERN_SLOT + BlueprintShelf.SIZE, INLAY_MATERIAL = INLAY_ARROW + 1;
    private static final int UPGRADE_INPUT = 3, INLAY_BASE_INPUT = 4, INLAY_MATERIAL_INPUT = 5;
    private final BlueprintShelf shelf;
    private final DataSlot tab = DataSlot.standalone();
    private final DataSlot shape = DataSlot.standalone();
    private final Player crafter;
    static final int TIP = 0, SHAFT = 1, FEATHER = 2;
    public static final int OUTPUT = 3;
    private static final int PLAYER_START = 4, HOTBAR_START = 31, PLAYER_END = 40;
    private final SimpleContainer inputs = new SimpleContainer(6) {
        @Override
        public void setChanged() {
            super.setChanged();
            if (crafter.level().isClientSide()) return;
            FletchingBatch batch = recipe();
            result.setItem(0, batch == null ? ItemStack.EMPTY : batch.result());
        }
    };
    private final ResultContainer result = new ResultContainer();
    private final ContainerLevelAccess context;

    private final SimpleContainer holder = new SimpleContainer(1);

    public FletchingMenu(int syncId, Inventory inventory) {
        this(syncId, inventory, ContainerLevelAccess.NULL);
    }

    public FletchingMenu(int syncId, Inventory inventory, ContainerLevelAccess context) {
        super(MeowFletching.MENU, syncId);
        this.context = context;
        this.crafter = inventory.player;
        this.shelf = context.evaluate(BlueprintShelf::at).orElseGet(BlueprintShelf::new);
        addDataSlot(tab);
        addDataSlot(shape);
        inputSlot(TIP, 14, 46, "tip", FletchingBatch::isTip);
        inputSlot(SHAFT, 48, 46, "shaft", this::acceptsBase);
        inputSlot(FEATHER, 82, 46, "feather", this::acceptsFeather);
        addSlot(new Slot(result, 0, 143, 46) {
            @Override public boolean isActive() { return activeTab() == INLAYS_TAB || activeTab() == ARROWS_TAB && hasAmmoInputs(); }
            @Override public boolean mayPickup(Player player) { return isActive() && hasCurrentResult(); }
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean isFake() { return true; }

            @Override
            public void onTake(Player player, ItemStack stack) {
                if (player.level().isClientSide()) return;
                FletchingBatch batch = recipe();
                if (batch == null) return;
                if (batch.levels() > 0 && !player.hasInfiniteMaterials()) player.giveExperienceLevels(-batch.levels());
                if (activeTab() == INLAYS_TAB) {
                    inputs.removeItem(INLAY_BASE_INPUT, batch.bases());
                    inputs.removeItem(INLAY_MATERIAL_INPUT, batch.tips());
                } else {
                    inputs.removeItem(UPGRADE_INPUT, batch.ingredients());
                    inputs.removeItem(TIP, batch.tips());
                    inputs.removeItem(SHAFT, batch.bases());
                    inputs.removeItem(FEATHER, batch.feathers());
                }
                batch.result().onCraftedBy(player, batch.count());
                context.execute((world, pos) -> world.playSound(null, pos, SoundEvents.VILLAGER_WORK_FLETCHER,
                    SoundSource.BLOCKS, 0.6f, 1.0f));
            }
        });
        addStandardInventorySlots(inventory, 8, 102);
        addSlot(new Slot(holder, 0, 16, 26) {
            @Override public boolean isActive() { return quiversTab(); }
            @Override public boolean mayPickup(Player player) { return isActive(); }
            @Override public boolean mayPlace(ItemStack stack) { return isActive() && Quiver.isQuiver(stack); }
        });
        inputSlot(UPGRADE_INPUT, 110, 26, null, this::acceptsIngredient);
        for (int i = 0; i < BlueprintShelf.SIZE; i++) {
            int pattern = i;
            addSlot(new Slot(shelf, i, 31 + (i % 4) * 32, 43 + (i / 4) * 22) {
                @Override public boolean isActive() { return activeTab() == BLUEPRINTS_TAB; }
                @Override public int getMaxStackSize() { return 1; }
                @Override public boolean mayPlace(ItemStack stack) { return isActive() && stack.is(BlueprintShelf.pattern(pattern)); }
                @Override public boolean mayPickup(Player player) { return isActive(); }
            });
        }
        inputSlot(INLAY_BASE_INPUT, 26, 46, null, ArrowInlays::complete);
        inputSlot(INLAY_MATERIAL_INPUT, 74, 46, null, ArrowInlays::ingredient);
    }

    private boolean hasAmmoInputs() {
        return !inputs.getItem(SHAFT).isEmpty() || !inputs.getItem(TIP).isEmpty() || !inputs.getItem(FEATHER).isEmpty();
    }

    private boolean acceptsBase(ItemStack stack) {
        if (stack.is(Items.FEATHER) || HeadMaterial.fromRaw(stack.getItem()) != null)
            return inputs.getItem(TIP).isEmpty() && inputs.getItem(FEATHER).isEmpty();
        var parts = ArrowParts.appearance(stack.getItem());
        if (parts == null) return ArrowParts.Body.fromRaw(stack.getItem()) != null;
        if (!parts.tipped || !parts.feathered || !stack.has(MeowFletching.BOOSTED_FLIGHT)) return true;
        var upgrade = ShaftUpgrade.forMaterial(stack);
        return upgrade != null && !upgrade.active(stack) && supports(upgrade);
    }

    private boolean acceptsFeather(ItemStack stack) {
        var parts = ArrowParts.appearance(inputs.getItem(SHAFT).getItem());
        return parts != null && parts.feathered ? stack.is(MeowFletching.BOOSTED_FLETCHING)
            && !inputs.getItem(SHAFT).has(MeowFletching.BOOSTED_FLIGHT) : FletchingBatch.isFeather(stack);
    }

    private boolean showPart(int index) {
        if (!inputs.getItem(index).isEmpty()) return true; // Leftovers can always be taken back.
        var base = inputs.getItem(SHAFT);
        if (ArrowParts.Body.fromRaw(base.getItem()) != null) return true;
        var parts = ArrowParts.appearance(base.getItem());
        if (parts == null) return false;
        return index == TIP ? !parts.tipped : !parts.feathered || !base.has(MeowFletching.BOOSTED_FLIGHT);
    }

    public int activeTab() { return tab.get(); }
    public boolean supports(HeadShape candidate) { return candidate.available(shelf); }
    public boolean supports(ShaftUpgrade candidate) { return shelf.installed(candidate.shelfSlot); }
    public ShaftUpgrade upgradeOption() {
        var base = inputs.getItem(SHAFT);
        if (base.has(MeowFletching.ATTUNED) || !inputs.getItem(TIP).isEmpty() || !inputs.getItem(FEATHER).isEmpty()) return null;
        return ShaftUpgrade.forMaterial(base);
    }

    private boolean hasUpgradeIngredientSlot() {
        var upgrade = upgradeOption();
        return upgrade != null && supports(upgrade);
    }
    private boolean acceptsIngredient(ItemStack stack) {
        var upgrade = upgradeOption();
        return upgrade != null && supports(upgrade) && stack.is(upgrade.ingredient);
    }

    public boolean quiversTab() { return tab.get() == QUIVERS_TAB; }
    public ItemStack quiver() { return holder.getItem(0); }
    public HeadMaterial headMaterial() {
        var tip = inputs.getItem(TIP);
        return HeadMaterial.fromRaw((tip.isEmpty() ? inputs.getItem(SHAFT) : tip).getItem());
    }
    public boolean shapingHead() { return activeTab() == ARROWS_TAB && headMaterial() != null; }
    public HeadShape selectedShape() { return HeadShape.values()[shape.get()]; }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == ARROWS_TAB || id == QUIVERS_TAB || id == BLUEPRINTS_TAB || id == INLAYS_TAB) {
            tab.set(id);
            inputs.setChanged();
            return true;
        }
        if (id >= FIRST_SHAPE && id < FIRST_SHAPE + HeadShape.values().length) {
            var next = HeadShape.values()[id - FIRST_SHAPE];
            if (!shapingHead() || !supports(next)) return false;
            shape.set(next.ordinal());
            inputs.setChanged();
            return true;
        }
        if (!quiversTab() || !Quiver.isQuiver(quiver())) return false;
        if (id >= FIRST_ORDER && id < FIRST_ORDER + PocketOrder.values().length) {
            if (Quiver.slots(quiver()) == 1) return false;
            quiver().set(MeowFletching.POCKET_ORDER, PocketOrder.values()[id - FIRST_ORDER]);
            return true;
        }
        if (id < FIRST_LAYOUT || id >= FIRST_ORDER) return false;
        return Quiver.changeLayout(quiver(), id - FIRST_LAYOUT + 1);
    }

    @Override
    public void clicked(int index, int button, ContainerInput action, Player player) {
        if (shelf.removed()) return;
        if (index >= 0 && index < slots.size() && !getSlot(index).isActive()) return;
        super.clicked(index, button, action, player);
    }

    private void inputSlot(int inputIndex, int x, int y, String silhouette, Predicate<ItemStack> accepts) {
        Identifier icon = silhouette == null ? null : Identifier.fromNamespaceAndPath(MeowFletching.ID, "container/fletching/" + silhouette);
        addSlot(new Slot(inputs, inputIndex, x, y) {
            @Override public boolean isActive() {
                if (inputIndex >= INLAY_BASE_INPUT) return activeTab() == INLAYS_TAB;
                if (activeTab() != ARROWS_TAB) return false;
                if (inputIndex == TIP || inputIndex == FEATHER) return showPart(inputIndex);
                return inputIndex != UPGRADE_INPUT || hasUpgradeIngredientSlot();
            }
            @Override public boolean mayPickup(Player player) { return isActive(); }
            @Override public boolean mayPlace(ItemStack stack) { return isActive() && accepts.test(stack); }
            @Override public Identifier getNoItemIcon() { return icon; }
        });
    }

    private FletchingBatch recipe() {
        if (activeTab() == INLAYS_TAB) return ArrowInlays.apply(inputs.getItem(INLAY_BASE_INPUT), inputs.getItem(INLAY_MATERIAL_INPUT));
        if (activeTab() != ARROWS_TAB) return null;
        var ingredient = inputs.getItem(UPGRADE_INPUT);
        var upgrade = upgradeOption();
        if (!ingredient.isEmpty() && upgrade != null) {
            if (!ingredient.is(upgrade.ingredient) || !supports(upgrade) || ingredient.getCount() < ShaftUpgrade.INGREDIENT_COUNT
                || (!crafter.hasInfiniteMaterials() && crafter.experienceLevel < ShaftUpgrade.LEVELS)) return null;
            return upgrade.upgrade(inputs.getItem(SHAFT));
        }
        var selected = selectedShape();
        var base = inputs.getItem(SHAFT);
        var tip = inputs.getItem(TIP);
        var feather = inputs.getItem(FEATHER);
        var chosen = supports(selected) ? selected : HeadShape.BASIC;
        if (tip.isEmpty() && feather.isEmpty()) {
            var head = HeadMaterial.fromRaw(base.getItem());
            if (head != null || base.is(Items.FEATHER)) {
                var part = head == null ? MeowFletching.FLETCHING : head.point(chosen);
                return new FletchingBatch(1, 0, 0, new ItemStack(part, FletchingBatch.PIECES), 0, 0);
            }
        }
        return FletchingBatch.match(base, tip, feather, chosen);
    }

    private boolean hasCurrentResult() {
        if (crafter.level().isClientSide()) return !result.getItem(0).isEmpty();
        var batch = recipe();
        return batch != null && ItemStack.matches(result.getItem(0), batch.result());
    }

    @Override public void broadcastChanges() {
        if (!crafter.level().isClientSide()) {
            if (!inputs.getItem(UPGRADE_INPUT).isEmpty() && !acceptsIngredient(inputs.getItem(UPGRADE_INPUT))) {
                var unused = inputs.removeItemNoUpdate(UPGRADE_INPUT);
                crafter.getInventory().placeItemBackInInventory(unused, Prediction.PREDICTED);
            }
            if (!supports(selectedShape())) shape.set(HeadShape.BASIC.ordinal());
            var batch = recipe();
            var expected = batch == null ? ItemStack.EMPTY : batch.result();
            if (!ItemStack.matches(result.getItem(0), expected)) result.setItem(0, expected);
        }
        super.broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (shelf.removed()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.isActive() || !slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved;
        if (index < PLAYER_START || index >= HOLDER) {
            moved = moveItemStackTo(stack, PLAYER_START, PLAYER_END, index == OUTPUT);
        } else {
            if (activeTab() == BLUEPRINTS_TAB) moved = moveItemStackTo(stack, FIRST_PATTERN_SLOT, FIRST_PATTERN_SLOT + BlueprintShelf.SIZE, false);
            else if (activeTab() == INLAYS_TAB) moved = moveItemStackTo(stack, INLAY_ARROW, INLAY_MATERIAL + 1, false);
            else if (!quiversTab() && acceptsIngredient(stack)) moved = moveItemStackTo(stack, UPGRADE_SLOT, UPGRADE_SLOT + 1, false);
            else if (!quiversTab()) moved = moveItemStackTo(stack, TIP, OUTPUT, false);
            else moved = Quiver.isQuiver(stack) && moveItemStackTo(stack, HOLDER, HOLDER + 1, false);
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
        return !shelf.removed() && stillValid(context, player, Blocks.FLETCHING_TABLE);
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
