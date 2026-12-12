package dev.meow.fletching;

import java.util.function.Predicate;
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
import net.minecraft.world.item.Item;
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
    public static final int PARTS_TAB = INLAYS_TAB + 1;
    /** Next and previous stored pattern for the pattern slot. */
    public static final int NEXT_PATTERN = PARTS_TAB + 1, PREVIOUS_PATTERN = NEXT_PATTERN + 1;
    /** Picks the stored inlay material, one id per entry of {@link #SUPPLIES}. */
    public static final int FIRST_INLAY_PICK = PREVIOUS_PATTERN + 1;
    public static final int CUT_SLOT = INLAY_MATERIAL + 1, FIRST_TOOL = CUT_SLOT + 1, FIRST_SUPPLY = FIRST_TOOL + 3;
    private static final int CUT_INPUT = 6, TOOL_INPUT = 7;
    static final int SUPPLY_INPUT = 10;
    public static final java.util.List<net.minecraft.world.item.Item> SUPPLIES = java.util.List.of(Items.RESIN_CLUMP, Items.ECHO_SHARD,
        Items.SLIME_BALL, Items.PRISMARINE_SHARD, Items.QUARTZ, Items.AMETHYST_SHARD);
    public static final int INLAY_OUTPUT = FIRST_SUPPLY + SUPPLIES.size();
    /** Takes the plan that unlocks the page on display. */
    public static final int INSTALL_SLOT = INLAY_OUTPUT + 1;
    /** The pattern in use on Ammo and Parts; with storage it may stay empty and borrow a stored one. */
    public static final int PATTERN_SLOT = INSTALL_SLOT + 1;
    static final int SUPPLY_END = SUPPLY_INPUT + SUPPLIES.size();
    // Appended after the supplies: saved tables keep every older index.
    static final int PATTERN_INPUT = SUPPLY_END;
    static final int STORED_INPUTS = PATTERN_INPUT + 1;
    private final BlueprintShelf shelf;
    private final DataSlot tab = DataSlot.standalone();
    private final DataSlot stations = DataSlot.standalone();
    private final DataSlot shape = DataSlot.standalone();
    private final DataSlot chosen = DataSlot.standalone();
    private final DataSlot inlayPick = DataSlot.standalone();
    private final Player crafter;
    public static final int TIP = 0, SHAFT = 1, FEATHER = 2;
    public static final int OUTPUT = 3;
    private static final int PLAYER_START = 4, HOTBAR_START = 31, PLAYER_END = 40;
    private final SimpleContainer inputs;
    private final Runnable refresh = this::refreshResult;
    private final ResultContainer result = new ResultContainer();
    private final ContainerLevelAccess context;

    private final SimpleContainer holder;
    // A plan is consumed the moment it lands here, so the container never keeps an item.
    private final SimpleContainer installer = new SimpleContainer(1) {
        @Override public void setChanged() {
            super.setChanged();
            var plan = getItem(0);
            int upgrade = BlueprintShelf.upgradeOf(plan);
            if (upgrade == 0) return;
            removeAllItems();
            if (crafter.level().isClientSide()) return;
            shelf.install(upgrade);
            updateStations();
            refreshResult();
        }
    };

    public FletchingMenu(int syncId, Inventory inventory) {
        this(syncId, inventory, ContainerLevelAccess.NULL);
    }

    public FletchingMenu(int syncId, Inventory inventory, ContainerLevelAccess context) {
        super(MeowFletching.MENU, syncId);
        this.context = context;
        this.crafter = inventory.player;
        this.shelf = context.evaluate(BlueprintShelf::at).orElseGet(BlueprintShelf::new);
        inputs = shelf.inputs;
        holder = shelf.holder;
        if (!crafter.level().isClientSide()) shelf.viewers.add(refresh);
        addDataSlot(tab);
        addDataSlot(shape);
        addDataSlot(stations);
        addDataSlot(chosen);
        addDataSlot(inlayPick);
        chosen.set(-1);
        inlayPick.set(-1);
        updateStations();
        // Positions follow the wooden board of the screen: sockets sit on the groove, tools on the rack.
        inputSlot(TIP, 22, 70, FletchingBatch::isTip);
        inputSlot(SHAFT, 56, 70, this::acceptsBase);
        inputSlot(FEATHER, 90, 70, this::acceptsFeather);
        addResultSlot(142, 70, false);
        addStandardInventorySlots(inventory, 8, 140);
        addSlot(new Slot(holder, 0, 18, 27, Slot.Section.CONTAINER) {
            @Override public boolean isActive() { return quiversTab() && pageAvailable(QUIVERS_TAB); }
            @Override public boolean mayPickup(Player player) { return isActive(); }
            @Override public boolean mayPlace(ItemStack stack) { return isActive() && Quiver.isQuiver(stack); }
        });
        inputSlot(UPGRADE_INPUT, 90, 70, this::acceptsIngredient);
        for (int i = 0; i < BlueprintShelf.SIZE; i++) {
            int pattern = i;
            addSlot(new Slot(shelf, i, 17 + i * 25, 55, Slot.Section.CONTAINER) {
                @Override public boolean isActive() { return activeTab() == BLUEPRINTS_TAB && pageAvailable(BLUEPRINTS_TAB); }
                @Override public int getMaxStackSize() { return 1; }
                @Override public boolean mayPlace(ItemStack stack) { return isActive() && stack.is(BlueprintShelf.pattern(pattern)); }
                @Override public boolean mayPickup(Player player) { return isActive(); }
            });
        }
        inputSlot(INLAY_BASE_INPUT, 60, 62, ArrowInlays::complete);
        inputSlot(INLAY_MATERIAL_INPUT, 60, 27, ArrowInlays::ingredient);
        inputSlot(CUT_INPUT, 22, 70, stack -> FletchingBatch.cut(stack, HeadShape.BASIC) != null);
        for (var tool : BenchTool.values()) inputSlot(TOOL_INPUT + tool.ordinal(), 14 + tool.ordinal() * 21, 25, tool::accepts);
        for (int i = 0; i < SUPPLIES.size(); i++) {
            var supply = SUPPLIES.get(i);
            inputSlot(SUPPLY_INPUT + i, 17 + i * 25, 87, stack -> stack.is(supply));
        }
        addResultSlot(141, 62, true);
        addSlot(new Slot(installer, 0, 81, 61, Slot.Section.INPUT) {
            @Override public boolean isActive() { return lockedUpgrade() != 0; }
            @Override public int getMaxStackSize() { return 1; }
            @Override public boolean mayPlace(ItemStack stack) { return isActive() && BlueprintShelf.upgradeOf(stack) == lockedUpgrade(); }
            @Override public boolean mayPickup(Player player) { return false; }
        });
        addSlot(new Slot(inputs, PATTERN_INPUT, 150, 25, Slot.Section.INPUT) {
            @Override public boolean isActive() { return activeTab() == ARROWS_TAB || activeTab() == PARTS_TAB; }
            @Override public int getMaxStackSize() { return 1; }
            @Override public boolean mayPlace(ItemStack stack) { return isActive() && BlueprintShelf.isPattern(stack) && patternFits(stack.getItem()); }
            @Override public boolean mayPickup(Player player) { return isActive(); }
        });
        refreshResult();
    }

    private void addResultSlot(int x, int y, boolean forInlays) {
        addSlot(new Slot(result, 0, x, y, Slot.Section.RESULT) {
            @Override public boolean isActive() { return forInlays ? activeTab() == INLAYS_TAB && pageAvailable(INLAYS_TAB) : activeTab() == PARTS_TAB || activeTab() == ARROWS_TAB && hasAmmoInputs(); }
            @Override public boolean mayPickup(Player player) { return isActive() && hasCurrentResult(); }
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean isFake() { return true; }

            @Override
            public void onTake(Player player, ItemStack stack) {
                if (player.level().isClientSide()) return;
                FletchingBatch batch = recipe();
                if (batch == null) return;
                if (batch.levels() > 0 && !player.hasInfiniteMaterials()) player.giveExperienceLevels(-batch.levels());
                wearTools(player);
                if (activeTab() == PARTS_TAB) inputs.removeItem(CUT_INPUT, batch.bases());
                else if (activeTab() == INLAYS_TAB) {
                    inputs.removeItem(INLAY_BASE_INPUT, batch.bases());
                    int supply = storedInlay();
                    inputs.removeItem(supply < 0 ? INLAY_MATERIAL_INPUT : SUPPLY_INPUT + supply, batch.tips());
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
    }

    private void refreshResult() {
        if (crafter.level().isClientSide()) return;
        var batch = recipe();
        result.setItem(0, batch == null ? ItemStack.EMPTY : batch.result());
    }

    private boolean hasAmmoInputs() {
        return !inputs.getItem(SHAFT).isEmpty() || !inputs.getItem(TIP).isEmpty() || !inputs.getItem(FEATHER).isEmpty();
    }

    private boolean acceptsBase(ItemStack stack) {
        return ArrowParts.Body.fromRaw(stack.getItem()) != null || ArrowParts.appearance(stack.getItem()) != null;
    }

    private boolean acceptsFeather(ItemStack stack) {
        var base = inputs.getItem(SHAFT);
        var parts = ArrowParts.appearance(base.getItem());
        if (parts == null || !parts.feathered) return FletchingBatch.isFeather(stack);
        var special = FlightVane.fromPart(stack);
        return special != null && !base.has(special.component());
    }

    private boolean showPart(int index) {
        if (!inputs.getItem(index).isEmpty()) return true; // Leftovers can always be taken back.
        if (tuning() != null) return false;
        var base = inputs.getItem(SHAFT);
        if (ArrowParts.Body.fromRaw(base.getItem()) != null) return true;
        var parts = ArrowParts.appearance(base.getItem());
        if (parts == null) return false;
        return index != TIP || !parts.tipped;
    }

    /** The table plan a page needs, or 0 for the pages every table has. */
    public static int upgradeFor(int page) {
        if (page == BLUEPRINTS_TAB) return BlueprintShelf.STORAGE;
        if (page == INLAYS_TAB) return BlueprintShelf.INLAYS;
        if (page == QUIVERS_TAB) return BlueprintShelf.QUIVERS;
        return 0;
    }

    public boolean pageAvailable(int page) {
        int upgrade = upgradeFor(page);
        return upgrade == 0 || (stations.get() & upgrade) != 0;
    }

    public boolean hasStorage() { return (stations.get() & BlueprintShelf.STORAGE) != 0; }

    /** The plan the page on display still waits for, or 0 once it works. */
    public int lockedUpgrade() { return pageAvailable(activeTab()) ? 0 : upgradeFor(activeTab()); }

    // Plans stay in the table until it breaks, so a page never closes under a player.
    private boolean updateStations() {
        if (!crafter.level().isClientSide()) stations.set(shelf.upgrades());
        return false;
    }

    public int activeTab() { return tab.get(); }
    public boolean supports(HeadShape candidate) {
        return candidate == HeadShape.BASIC || patternAvailable(candidate == HeadShape.BARBED ? MeowFletching.BARBED_PATTERN : MeowFletching.PIERCING_PATTERN);
    }
    public boolean supports(ShaftUpgrade candidate) { return selectedPattern() == BlueprintShelf.pattern(candidate.shelfSlot); }

    /** A pattern counts when it sits in the pattern slot, or in the storage of a table that has one. */
    public boolean patternAvailable(Item pattern) {
        if (inputs.getItem(PATTERN_INPUT).is(pattern)) return true;
        int slot = BlueprintShelf.slotOf(pattern);
        return hasStorage() && slot >= 0 && shelf.installed(slot);
    }

    /** Ammo takes every pattern, Parts only the arrowhead shapes. */
    public boolean patternFits(Item pattern) {
        return activeTab() == ARROWS_TAB ? BlueprintShelf.isPattern(pattern.getDefaultInstance())
            : activeTab() == PARTS_TAB && BlueprintShelf.isHeadPattern(pattern);
    }

    /** The pattern this page works with: the one in the slot, else the stored one picked with the arrows. */
    public Item selectedPattern() {
        var held = inputs.getItem(PATTERN_INPUT);
        if (!held.isEmpty()) return patternFits(held.getItem()) ? held.getItem() : null;
        int slot = chosen.get();
        if (slot < 0 || slot >= BlueprintShelf.SIZE || !hasStorage() || !shelf.installed(slot)) return null;
        var pattern = BlueprintShelf.pattern(slot);
        return patternFits(pattern) ? pattern : null;
    }

    /** Stored patterns the arrows cycle through on this page. Empty without storage or with a pattern in the slot. */
    public java.util.List<Item> storedPatterns() {
        var list = new java.util.ArrayList<Item>();
        if (!hasStorage() || !inputs.getItem(PATTERN_INPUT).isEmpty()) return list;
        for (int i = 0; i < BlueprintShelf.SIZE; i++) {
            if (shelf.installed(i) && patternFits(BlueprintShelf.pattern(i))) list.add(BlueprintShelf.pattern(i));
        }
        return list;
    }

    private boolean cyclePattern(int step) {
        var options = new java.util.ArrayList<Item>();
        options.add(null);
        options.addAll(storedPatterns());
        if (options.size() == 1) return false;
        int at = Math.max(0, options.indexOf(selectedPattern()));
        var next = options.get(Math.floorMod(at + step, options.size()));
        chosen.set(next == null ? -1 : BlueprintShelf.slotOf(next));
        refreshResult();
        return true;
    }

    /** Ammo reads the arrowhead shape from the selected pattern. */
    private HeadShape arrowShape() {
        var pattern = selectedPattern();
        if (pattern == MeowFletching.BARBED_PATTERN) return HeadShape.BARBED;
        if (pattern == MeowFletching.PIERCING_PATTERN) return HeadShape.PIERCING;
        return HeadShape.BASIC;
    }

    /** A shaft pattern turns the Ammo groove into tuning: base plus catalyst, no head or flight. */
    public ShaftUpgrade tuning() {
        if (activeTab() != ARROWS_TAB || !inputs.getItem(TIP).isEmpty() || !inputs.getItem(FEATHER).isEmpty()) return null;
        var pattern = selectedPattern();
        for (var upgrade : ShaftUpgrade.values()) if (BlueprintShelf.pattern(upgrade.shelfSlot) == pattern) return upgrade;
        return null;
    }

    public ShaftUpgrade upgradeOption() {
        var upgrade = tuning();
        return upgrade == null || inputs.getItem(SHAFT).has(MeowFletching.ATTUNED) ? null : upgrade;
    }

    private boolean hasUpgradeIngredientSlot() { return upgradeOption() != null; }
    private boolean acceptsIngredient(ItemStack stack) {
        var upgrade = upgradeOption();
        return upgrade != null && stack.is(upgrade.ingredient);
    }

    /**
     * With storage the inlay material comes from the stored supplies, picked on the note; a material
     * still lying in the slot goes first. Returns the supply index in use, or -1 for the slot.
     */
    public int storedInlay() {
        if (!hasStorage() || !inputs.getItem(INLAY_MATERIAL_INPUT).isEmpty()) return -1;
        int pick = inlayPick.get();
        if (pick >= 0 && pick < SUPPLIES.size() && !inputs.getItem(SUPPLY_INPUT + pick).isEmpty()) return pick;
        for (int i = 0; i < SUPPLIES.size(); i++) if (!inputs.getItem(SUPPLY_INPUT + i).isEmpty()) return i;
        return -1;
    }

    public ItemStack inlayMaterial() {
        int supply = storedInlay();
        return inputs.getItem(supply < 0 ? INLAY_MATERIAL_INPUT : SUPPLY_INPUT + supply);
    }

    /** Stored amount of one inlay supply, for the note. */
    public int storedSupply(int supply) { return inputs.getItem(SUPPLY_INPUT + supply).getCount(); }

    public boolean quiversTab() { return tab.get() == QUIVERS_TAB; }
    public ItemStack quiver() { return holder.getItem(0); }
    public HeadMaterial headMaterial() {
        var tip = inputs.getItem(TIP);
        return HeadMaterial.fromRaw((activeTab() == PARTS_TAB ? inputs.getItem(CUT_INPUT) : tip).getItem());
    }
    public boolean shapingHead() { return activeTab() == PARTS_TAB && headMaterial() != null; }
    public HeadShape selectedShape() { return HeadShape.values()[shape.get()]; }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (shelf.removed()) return false;
        updateStations();
        if (id == PARTS_TAB || id == ARROWS_TAB || id == QUIVERS_TAB || id == BLUEPRINTS_TAB || id == INLAYS_TAB) {
            tab.set(id);
            refreshResult();
            return true;
        }
        if (id == NEXT_PATTERN || id == PREVIOUS_PATTERN) return cyclePattern(id == NEXT_PATTERN ? 1 : -1);
        if (id >= FIRST_INLAY_PICK && id < FIRST_INLAY_PICK + SUPPLIES.size()) {
            int supply = id - FIRST_INLAY_PICK;
            if (activeTab() != INLAYS_TAB || !hasStorage() || inputs.getItem(SUPPLY_INPUT + supply).isEmpty()) return false;
            inlayPick.set(supply);
            refreshResult();
            return true;
        }
        if (id >= FIRST_SHAPE && id < FIRST_SHAPE + HeadShape.values().length) {
            var next = HeadShape.values()[id - FIRST_SHAPE];
            if (!shapingHead() || !supports(next)) return false;
            shape.set(next.ordinal());
            refreshResult();
            return true;
        }
        if (!quiversTab() || !pageAvailable(QUIVERS_TAB) || !Quiver.isQuiver(quiver())) return false;
        if (id >= FIRST_ORDER && id < FIRST_ORDER + PocketOrder.values().length) {
            if (Quiver.slots(quiver()) == 1) return false;
            quiver().set(MeowFletching.POCKET_ORDER, PocketOrder.values()[id - FIRST_ORDER]);
            holder.setChanged();
            return true;
        }
        if (id < FIRST_LAYOUT || id >= FIRST_ORDER) return false;
        if (!Quiver.changeLayout(quiver(), id - FIRST_LAYOUT + 1)) return false;
        holder.setChanged();
        return true;
    }

    @Override
    public void clicked(int index, int button, ContainerInput action, Player player) {
        if (shelf.removed() || updateStations()) return;
        if (index >= 0 && index < slots.size() && !getSlot(index).isActive()) return;
        super.clicked(index, button, action, player);
    }

    private void inputSlot(int inputIndex, int x, int y, Predicate<ItemStack> accepts) {
        addSlot(new Slot(inputs, inputIndex, x, y, Slot.Section.INPUT) {
            @Override public boolean isActive() {
                if (lockedUpgrade() != 0) return false;
                if (inputIndex >= SUPPLY_INPUT) return activeTab() == BLUEPRINTS_TAB;
                // The rack hangs on every working page; a tool is only required where it converts a whole material.
                if (inputIndex >= TOOL_INPUT) return activeTab() == BLUEPRINTS_TAB || activeTab() == ARROWS_TAB || activeTab() == PARTS_TAB;
                if (inputIndex == CUT_INPUT) return activeTab() == PARTS_TAB;
                if (inputIndex == INLAY_MATERIAL_INPUT) return activeTab() == INLAYS_TAB && (!hasStorage() || !inputs.getItem(inputIndex).isEmpty());
                if (inputIndex >= INLAY_BASE_INPUT) return activeTab() == INLAYS_TAB;
                if (activeTab() != ARROWS_TAB) return false;
                if (inputIndex == TIP || inputIndex == FEATHER) return showPart(inputIndex);
                return inputIndex != UPGRADE_INPUT || hasUpgradeIngredientSlot() || !inputs.getItem(UPGRADE_INPUT).isEmpty();
            }
            @Override public boolean mayPickup(Player player) { return isActive(); }
            @Override public boolean mayPlace(ItemStack stack) { return isActive() && accepts.test(stack); }
        });
    }

    public boolean needsTool(BenchTool tool) {
        boolean cut = activeTab() == PARTS_TAB;
        if (!cut && activeTab() != ARROWS_TAB) return false;
        var raw = inputs.getItem(CUT_INPUT);
        return switch (tool) {
            case PICK -> headMaterial() != null;
            case AXE -> ArrowParts.Body.fromRaw((cut ? raw : inputs.getItem(SHAFT)).getItem()) != null;
            case BLADE -> FletchingBatch.wholeFeather(cut ? raw : inputs.getItem(FEATHER));
        };
    }

    public boolean toolReady(BenchTool tool) {
        var stack = inputs.getItem(TOOL_INPUT + tool.ordinal());
        var head = headMaterial();
        return tool == BenchTool.PICK && head != null ? BenchTool.canShape(stack, head) : tool.accepts(stack);
    }

    private void wearTools(Player player) {
        if (player.hasInfiniteMaterials() || !(player.level() instanceof net.minecraft.server.level.ServerLevel level)) return;
        for (var tool : BenchTool.values()) {
            if (!needsTool(tool)) continue;
            var stack = inputs.getItem(TOOL_INPUT + tool.ordinal());
            stack.hurtAndBreak(1, level, player instanceof net.minecraft.server.level.ServerPlayer serverPlayer ? serverPlayer : null, broken -> {});
            inputs.setChanged();
        }
    }

    private FletchingBatch recipe() {
        if (activeTab() == INLAYS_TAB) return ArrowInlays.apply(inputs.getItem(INLAY_BASE_INPUT), inlayMaterial());
        for (var tool : BenchTool.values()) if (needsTool(tool) && !toolReady(tool)) return null;
        if (activeTab() == PARTS_TAB) return FletchingBatch.cut(inputs.getItem(CUT_INPUT), supports(selectedShape()) ? selectedShape() : HeadShape.BASIC);
        if (activeTab() != ARROWS_TAB) return null;
        var ingredient = inputs.getItem(UPGRADE_INPUT);
        var upgrade = upgradeOption();
        if (!ingredient.isEmpty() && upgrade != null) {
            if (!ingredient.is(upgrade.ingredient) || ShaftUpgrade.forMaterial(inputs.getItem(SHAFT)) != upgrade
                || ingredient.getCount() < ShaftUpgrade.INGREDIENT_COUNT
                || (!crafter.hasInfiniteMaterials() && crafter.experienceLevel < ShaftUpgrade.LEVELS)) return null;
            return upgrade.upgrade(inputs.getItem(SHAFT), crafter);
        }
        var base = inputs.getItem(SHAFT);
        var tip = inputs.getItem(TIP);
        var feather = inputs.getItem(FEATHER);
        return FletchingBatch.match(base, tip, feather, arrowShape());
    }

    private boolean hasCurrentResult() {
        if (crafter.level().isClientSide()) return !result.getItem(0).isEmpty();
        var batch = recipe();
        return batch != null && ItemStack.matches(result.getItem(0), batch.result());
    }

    @Override public void broadcastChanges() {
        if (!crafter.level().isClientSide()) {
            updateStations();
            if (!supports(selectedShape())) shape.set(HeadShape.BASIC.ordinal());
            var batch = recipe();
            var expected = batch == null ? ItemStack.EMPTY : batch.result();
            if (!ItemStack.matches(result.getItem(0), expected)) result.setItem(0, expected);
        }
        super.broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (shelf.removed() || updateStations()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.isActive() || !slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved;
        boolean takingResult = slot.container == result;
        if (index < PLAYER_START || index >= HOLDER) {
            moved = moveItemStackTo(stack, PLAYER_START, PLAYER_END, takingResult);
        } else {
            if (lockedUpgrade() != 0) {
                moved = BlueprintShelf.upgradeOf(stack) == lockedUpgrade() && moveItemStackTo(stack, INSTALL_SLOT, INSTALL_SLOT + 1, false);
            } else if (activeTab() == BLUEPRINTS_TAB) {
                if (BlueprintShelf.isPattern(stack)) moved = moveItemStackTo(stack, FIRST_PATTERN_SLOT, FIRST_PATTERN_SLOT + BlueprintShelf.SIZE, false);
                else moved = moveItemStackTo(stack, FIRST_TOOL, INLAY_OUTPUT, false);
            } else if ((activeTab() == ARROWS_TAB || activeTab() == PARTS_TAB) && BlueprintShelf.isPattern(stack)) {
                moved = patternFits(stack.getItem()) && moveItemStackTo(stack, PATTERN_SLOT, PATTERN_SLOT + 1, false);
            } else if (activeTab() == PARTS_TAB || activeTab() == ARROWS_TAB && java.util.Arrays.stream(BenchTool.values()).anyMatch(t -> t.accepts(stack))) {
                moved = java.util.Arrays.stream(BenchTool.values()).anyMatch(t -> t.accepts(stack))
                    ? moveItemStackTo(stack, FIRST_TOOL, FIRST_SUPPLY, false)
                    : moveItemStackTo(stack, CUT_SLOT, CUT_SLOT + 1, false);
            }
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
        if (takingResult && !stack.isEmpty()) player.drop(stack, false, Prediction.PREDICTED);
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
        result.clearContent();
        if (crafter.level().isClientSide()) return;
        shelf.viewers.remove(refresh);
        clearContainer(player, installer);
        // Without storage the table is a plain workbench: the last one to leave takes the work along.
        if (shelf.removed() || shelf.has(BlueprintShelf.STORAGE) || !shelf.viewers.isEmpty()) return;
        clearContainer(player, inputs);
        clearContainer(player, holder);
    }
}
