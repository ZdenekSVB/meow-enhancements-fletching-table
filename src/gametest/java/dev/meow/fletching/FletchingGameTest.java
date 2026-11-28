package dev.meow.fletching;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.network.chat.Component;
import java.util.List;
import static dev.meow.fletching.FletchingMenu.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

public final class FletchingGameTest {
    @GameTest
    public void materialEconomy(GameTestHelper context) {
        var player = context.makeMockPlayer(GameType.SURVIVAL);
        var menu = new FletchingMenu(1, player.getInventory());
        checkCraft(context, menu, player, Items.STICK, 1, Items.FLINT, 1, Items.FEATHER, 1, Items.ARROW, 6);
        checkCraft(context, menu, player, Items.STICK, 1, null, 0, null, 0, MeowFletching.WOODEN, 4);
        checkCraft(context, menu, player, null, 0, Items.FLINT, 1, null, 0, MeowFletching.FLINT_POINT, 4);
        checkCraft(context, menu, player, null, 0, null, 0, Items.FEATHER, 1, MeowFletching.FLETCHING, 4);
        checkCraft(context, menu, player, Items.STICK, 1, null, 0, Items.FEATHER, 1, MeowFletching.FEATHERED, 4);
        checkCraft(context, menu, player, Items.STICK, 1, Items.FLINT, 1, null, 0, MeowFletching.FLINT, 4);
        checkCraft(context, menu, player, MeowFletching.FEATHERED, 4, Items.FLINT, 1, null, 0, Items.ARROW, 4);
        checkCraft(context, menu, player, MeowFletching.FLINT, 4, null, 0, Items.FEATHER, 1, Items.ARROW, 4);
        checkCraft(context, menu, player, MeowFletching.FEATHERED, 1, MeowFletching.FLINT_POINT, 1, null, 0, Items.ARROW, 1);
        checkCraft(context, menu, player, MeowFletching.WOODEN, 1, MeowFletching.FLINT_POINT, 1,
            MeowFletching.FLETCHING, 1, Items.ARROW, 1);
        checkCraft(context, menu, player, MeowFletching.WOODEN, 4, Items.FLINT, 1, MeowFletching.FLETCHING, 4, Items.ARROW, 4);
        menu.getSlot(SHAFT).set(new ItemStack(MeowFletching.FEATHERED, 3));
        menu.getSlot(TIP).set(new ItemStack(Items.FLINT));
        context.assertFalse(menu.getSlot(OUTPUT).hasItem(), "Three arrows cannot use one whole flint");
        menu.getSlot(SHAFT).set(new ItemStack(MeowFletching.FEATHERED, 4));
        menu.setCarried(new ItemStack(Items.ARROW, 61));
        menu.clicked(OUTPUT, 0, ContainerInput.PICKUP, player);
        context.assertValueEqual(menu.getCarried().getCount(), 61, "An oversized batch cannot fit on the cursor");
        context.assertValueEqual(menu.getSlot(TIP).getItem().getCount(), 1, "A failed pickup keeps the flint");
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(OUTPUT, 1, ContainerInput.PICKUP, player);
        context.assertValueEqual(menu.getCarried().getCount(), 4, "Right click takes the full batch");
        menu.setCarried(ItemStack.EMPTY);
        menu.getSlot(SHAFT).set(new ItemStack(Items.STICK, 3));
        menu.clicked(OUTPUT, 0, ContainerInput.QUICK_MOVE, player);
        context.assertValueEqual(player.getInventory().countItem(MeowFletching.WOODEN), 12, "Shift-click crafts repeat batches");
        context.assertFalse(menu.getSlot(OUTPUT).hasItem(), "Shift-click clears exhausted preview");
        menu.getSlot(SHAFT).set(new ItemStack(Items.STICK));
        for (int i = 4; i < 40; i++) menu.getSlot(i).set(new ItemStack(Items.STONE, 64));
        menu.clicked(OUTPUT, 0, ContainerInput.QUICK_MOVE, player);
        context.assertValueEqual(menu.getSlot(SHAFT).getItem().getCount(), 1, "Full inventory keeps ingredients");
        context.succeed();
    }

    @GameTest
    public void specializedArrows(GameTestHelper context) {
        var player = context.makeMockPlayer(GameType.SURVIVAL);
        var menu = new FletchingMenu(1, player.getInventory());
        checkCraft(context, menu, player, null, 0, Items.IRON_INGOT, 1, null, 0, MeowFletching.PIERCING_POINT, 4);
        checkCraft(context, menu, player, null, 0, MeowFletching.FLINT_POINT, 1, null, 0, MeowFletching.BARBED_POINT, 1);
        checkCraft(context, menu, player, Items.STICK, 1, Items.IRON_INGOT, 1, Items.FEATHER, 1, MeowFletching.PIERCING, 6);
        for (var parts : new ArrowParts[]{ArrowParts.PIERCING, ArrowParts.BARBED}) {
            var bare = ArrowParts.of(parts.tip, false);
            checkCraft(context, menu, player, Items.STICK, 1, parts.tip, 4, null, 0, bare.item, 4);
            checkCraft(context, menu, player, bare.item, 4, null, 0, Items.FEATHER, 1, parts.item, 4);
            checkCraft(context, menu, player, MeowFletching.FEATHERED, 1, parts.tip, 1, null, 0, parts.item, 1);
            context.assertTrue(Quiver.isArrow(new ItemStack(parts.item)), "Quiver accepts " + parts.item);
        }
        context.succeed();
    }

    private static void checkCraft(GameTestHelper context, FletchingMenu menu, net.minecraft.world.entity.player.Player player,
                                   Item base, int bases, Item tip, int tips, Item feather, int feathers,
                                   Item product, int count) {
        if (base != null) context.assertTrue(menu.getSlot(SHAFT).mayPlace(new ItemStack(base)), "Shaft slot accepts " + base);
        if (tip != null) context.assertTrue(menu.getSlot(TIP).mayPlace(new ItemStack(tip)), "Tip slot accepts " + tip);
        if (feather != null) context.assertTrue(menu.getSlot(FEATHER).mayPlace(new ItemStack(feather)), "Feather slot accepts " + feather);
        menu.getSlot(SHAFT).set(base == null ? ItemStack.EMPTY : new ItemStack(base, bases));
        menu.getSlot(TIP).set(tip == null ? ItemStack.EMPTY : new ItemStack(tip, tips));
        menu.getSlot(FEATHER).set(feather == null ? ItemStack.EMPTY : new ItemStack(feather, feathers));
        ItemStack preview = menu.getSlot(OUTPUT).getItem();
        context.assertTrue(preview.getItem() == product && preview.getCount() == count, "Wrong preview for " + product);
        context.assertValueEqual(menu.getSlot(SHAFT).getItem().getCount(), bases, "Preview preserves shafts");
        context.assertValueEqual(menu.getSlot(TIP).getItem().getCount(), tips, "Preview preserves tips");
        context.assertValueEqual(menu.getSlot(FEATHER).getItem().getCount(), feathers, "Preview preserves feathers");
        menu.clicked(OUTPUT, 0, ContainerInput.PICKUP, player);
        context.assertTrue(menu.getCarried().getItem() == product && menu.getCarried().getCount() == count, "Wrong crafted output");
        menu.setCarried(ItemStack.EMPTY);
        for (int i = 0; i <= OUTPUT; i++) context.assertFalse(menu.getSlot(i).hasItem(), "Slot should be empty " + i);
        menu.clicked(OUTPUT, 0, ContainerInput.PICKUP, player);
        context.assertTrue(menu.getCarried().isEmpty(), "Repeated pickup cannot duplicate output");
    }

    @GameTest
    public void opensVanillaTable(GameTestHelper context) {
        var pos = new BlockPos(1, 1, 1);
        context.setBlock(pos, Blocks.FLETCHING_TABLE);
        var player = context.makeMockServerPlayerInLevel();
        player.setPos(Vec3.atCenterOf(context.absolutePos(pos)).add(1, 0, 0));
        context.useBlock(pos, player);
        context.assertTrue(player.containerMenu instanceof FletchingMenu, "Use should open the fletching table");
        var menu = (FletchingMenu) player.containerMenu;
        menu.getSlot(SHAFT).set(new ItemStack(Items.STICK, 2));
        menu.clicked(OUTPUT, 0, ContainerInput.SWAP, player);
        player.closeContainer();
        context.assertValueEqual(player.getInventory().countItem(MeowFletching.WOODEN), 4, "Hotbar swap pays for one batch");
        context.assertValueEqual(player.getInventory().countItem(Items.STICK), 1, "Closing returns unused input, not the preview");
        context.succeed();
    }

    @GameTest
    public void quiverWorkbench(GameTestHelper context) {
        var player = context.makeMockPlayer(GameType.SURVIVAL);
        var menu = new FletchingMenu(1, player.getInventory());
        menu.getSlot(SHAFT).set(new ItemStack(Items.STICK));
        menu.clickMenuButton(player, QUIVERS_TAB);
        menu.clicked(OUTPUT, 0, ContainerInput.PICKUP, player);
        context.assertTrue(menu.getCarried().isEmpty(), "The hidden crafting preview is inaccessible");
        var filled = new ItemStack(MeowFletching.QUIVER);
        Quiver.store(filled, List.of(new ItemStack(Items.ARROW, 49)));
        menu.setCarried(filled);
        menu.clicked(HOLDER, 0, ContainerInput.PICKUP, player);
        menu.getSlot(4).set(new ItemStack(Items.ARROW, 8));
        menu.clicked(4, 0, ContainerInput.QUICK_MOVE, player);
        context.assertValueEqual(menu.slots.size(), HOLDER + 1, "The table has no editable pockets");
        context.assertFalse(menu.clickMenuButton(player, FIRST_LAYOUT + 2), "The retired three-pocket layout cannot be requested");
        context.assertValueEqual(Quiver.contents(menu.quiver()).getFirst().getCount(), 49, "Table shift-click leaves ammunition in inventory");
        context.assertTrue(menu.clickMenuButton(player, FIRST_LAYOUT + 3), "The table can reconfigure a filled quiver");
        context.assertValueEqual(Quiver.contents(menu.quiver()).get(3).getCount(), 1, "49 arrows reach the fourth compartment");
        context.assertTrue(menu.clickMenuButton(player, FIRST_LAYOUT), "Compatible pockets can merge");
        menu.clicked(HOLDER, 0, ContainerInput.PICKUP, player);
        context.assertValueEqual(Quiver.contents(menu.getCarried()).getFirst().getCount(), 49, "Removing a quiver preserves its contents");
        menu.setCarried(ItemStack.EMPTY);
        menu.clickMenuButton(player, ARROWS_TAB);
        context.assertValueEqual(menu.getSlot(OUTPUT).getItem().getCount(), 4, "Switching tabs preserves unfinished crafting");
        context.succeed();
    }

    @GameTest
    public void portableQuiver(GameTestHelper context) {
        var player = context.makeMockPlayer(GameType.SURVIVAL);
        var inventory = player.getInventory();
        for (int count : Quiver.LAYOUTS) {
            var quiver = new ItemStack(MeowFletching.QUIVER);
            Quiver.changeLayout(quiver, count);
            int slot = count == 2 ? net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND : inventory.getSelectedSlot();
            inventory.setItem(slot, quiver);
            var menu = new QuiverMenu(1, inventory, new QuiverMenu.OpeningData(slot, count));
            context.assertValueEqual(menu.slots.size(), count + 36, "Only configured pockets are exposed");
            menu.setCarried(new ItemStack(Items.STICK));
            menu.clicked(0, 0, ContainerInput.PICKUP, player);
            context.assertTrue(menu.getSlot(0).getItem().isEmpty(), "Pockets accept only ammunition");
            var named = new ItemStack(Items.TIPPED_ARROW, 64);
            named.set(DataComponents.CUSTOM_NAME, Component.literal("Test arrows"));
            menu.setCarried(named.copy());
            menu.clicked(count - 1, 0, ContainerInput.PICKUP, player);
            int limit = 64 / count;
            context.assertTrue(ItemStack.matches(Quiver.contents(quiver).get(count - 1), named.copyWithCount(limit)), "Insertion preserves components and enforces capacity");
            context.assertValueEqual(menu.getCarried().getCount(), 64 - limit, "Overflow stays on the cursor");
            menu.setCarried(ItemStack.EMPTY);
            menu.clicked(count, slot, ContainerInput.SWAP, player);
            context.assertTrue(inventory.getItem(slot) == quiver, "The open quiver cannot be swapped away");
            menu.clicked(count - 1, 1, ContainerInput.PICKUP, player);
            context.assertValueEqual(menu.getCarried().getCount(), limit / 2, "Right-click withdraws half");
            menu.setCarried(ItemStack.EMPTY);
            var reopened = new QuiverMenu(2, inventory, new QuiverMenu.OpeningData(slot, count));
            context.assertValueEqual(reopened.getSlot(count - 1).getItem().getCount(), limit / 2, "Edits survive reopening");
            reopened.clicked(count - 1, 0, ContainerInput.QUICK_MOVE, player);
            context.assertTrue(Quiver.contents(quiver).get(count - 1).isEmpty(), "Shift-click withdraws ammunition");
            inventory.setItem(slot, quiver.copy());
            context.assertFalse(reopened.stillValid(player), "Replacing the open quiver invalidates the menu");
            reopened.setCarried(new ItemStack(Items.ARROW));
            reopened.clicked(0, 0, ContainerInput.PICKUP, player);
            context.assertTrue(Quiver.contents(inventory.getItem(slot)).getFirst().isEmpty(), "A stale menu cannot modify another quiver");
        }
        context.succeed();
    }

    @GameTest
    public void quiverLayoutsAndLegacyItems(GameTestHelper context) {
        var quiver = new ItemStack(MeowFletching.QUIVER);
        var named = new ItemStack(Items.TIPPED_ARROW, 8);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Saved arrow"));
        quiver.set(MeowFletching.POCKET, 2);
        Quiver.store(quiver, List.of(new ItemStack(Items.ARROW, 16), ItemStack.EMPTY, named));
        context.assertValueEqual(Quiver.slots(quiver), 4, "Old divided quivers gain a fourth compartment");
        quiver.set(MeowFletching.COMPARTMENTS, 3);
        var preview = (Quiver.Preview) quiver.getTooltipImage().orElseThrow();
        context.assertValueEqual(preview.pockets().size(), 4, "Stored three-pocket layouts also gain a fourth compartment");
        context.assertValueEqual(preview.selected(), 2, "The selected pocket stays in place");
        context.assertTrue(ItemStack.matches(preview.pockets().get(2), named), "Custom ammunition survives migration");
        context.assertTrue(preview.pockets().get(1).isEmpty() && preview.pockets().get(3).isEmpty(), "Empty compartments stay empty");
        context.assertValueEqual(preview.pockets().getFirst().getCount(), 16, "The first stack stays in place");
        context.assertTrue(Quiver.changeLayout(quiver, 2), "Fits into two compartments");
        context.assertValueEqual(Quiver.capacity(quiver), 32, "Two-pocket capacity");
        context.assertFalse(Quiver.changeLayout(quiver, 1), "Incompatible arrow stacks cannot merge");

        var oldFour = new ItemStack(MeowFletching.QUIVER);
        oldFour.set(MeowFletching.COMPARTMENTS, 4);
        oldFour.set(MeowFletching.POCKET, 3);
        Quiver.store(oldFour, List.of(ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, named));
        context.assertValueEqual(Quiver.capacity(oldFour), 16, "Existing four-pocket quivers gain space in each pocket");
        context.assertValueEqual(Quiver.selection(oldFour), 3, "Fourth pocket stays selected");
        context.assertTrue(ItemStack.matches(Quiver.contents(oldFour).get(3), named), "Fourth pocket keeps its stack");

        var single = new ItemStack(MeowFletching.QUIVER);
        Quiver.store(single, List.of(new ItemStack(Items.ARROW, 64)));
        context.assertValueEqual(Quiver.slots(single), 1, "An old single quiver stays single");
        context.assertTrue(Quiver.changeLayout(single, 2), "64 arrows fit in two compartments");
        context.assertValueEqual(Quiver.contents(single).get(1).getCount(), 32, "Exactly two full stacks");
        context.assertFalse(Quiver.changeLayout(single, 3), "Three compartments are no longer selectable");
        context.assertTrue(Quiver.changeLayout(single, 4), "64 arrows fit in four compartments");
        for (ItemStack pocket : Quiver.contents(single))
            context.assertValueEqual(pocket.getCount(), 16, "Each of the four compartments holds sixteen");
        context.assertTrue(Quiver.changeLayout(single, 1), "Can combine four full compartments");
        context.assertValueEqual(Quiver.contents(single).getFirst().getCount(), 64, "All arrows returned to one pocket");
        context.succeed();
    }

    @GameTest
    public void quiverPriorities(GameTestHelper context) {
        var player = context.makeMockPlayer(GameType.SURVIVAL);
        var inventory = player.getInventory();
        var bow = new ItemStack(Items.BOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        var belt = new ItemStack(MeowFletching.QUIVER);
        var pack = new ItemStack(MeowFletching.QUIVER);
        Quiver.changeLayout(pack, 4);
        Quiver.store(belt, List.of(new ItemStack(Items.ARROW, 4)));
        Quiver.store(pack, List.of(ItemStack.EMPTY, new ItemStack(Items.SPECTRAL_ARROW, 2),
            new ItemStack(MeowFletching.FEATHERED, 3)));
        pack.set(MeowFletching.POCKET_ORDER, PocketOrder.FIRST);
        inventory.setItem(3, belt);
        inventory.setItem(9, pack);
        context.assertTrue(player.getProjectile(bow).is(Items.ARROW), "Default order prefers the hotbar");
        player.setAttached(QuiverPriority.PREFERENCE, QuiverPriority.BACKPACK);
        context.assertTrue(player.getProjectile(bow).is(Items.SPECTRAL_ARROW), "Backpack first skips empty pocket zero");
        player.setAttached(QuiverPriority.PREFERENCE, QuiverPriority.FULLEST);
        context.assertTrue(player.getProjectile(bow).is(Items.SPECTRAL_ARROW), "Fullest quiver counts all pockets");
        pack.set(MeowFletching.POCKET_ORDER, PocketOrder.FULLEST);
        context.assertTrue(player.getProjectile(bow).is(MeowFletching.FEATHERED), "Fullest pocket can differ from first pocket");
        context.assertFalse(Quiver.cycle(pack, true), "An automatic quiver keeps its draw rule");
        bow.getItem().releaseUsing(bow, context.getLevel(), player, bow.getUseDuration(player) - 20);
        context.assertValueEqual(Quiver.contents(pack).get(2).getCount(), 2, "The shot spends only the chosen pocket");
        context.assertTrue(player.getProjectile(bow).is(Items.ARROW), "A tied total goes to the earlier inventory slot");
        player.setAttached(QuiverPriority.PREFERENCE, QuiverPriority.BACKPACK);
        context.assertTrue(player.getProjectile(bow).is(Items.SPECTRAL_ARROW), "Tied pockets choose the leftmost stack");
        inventory.setItem(3, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, belt);
        context.assertTrue(player.getProjectile(bow).is(Items.ARROW), "A usable held quiver takes priority");
        Quiver.store(belt, List.of());
        var crossbow = new ItemStack(Items.CROSSBOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, crossbow);
        crossbow.getItem().use(context.getLevel(), player, InteractionHand.MAIN_HAND);
        crossbow.getItem().onUseTick(context.getLevel(), player, crossbow,
            crossbow.getUseDuration(player) - CrossbowItem.getChargeDuration(crossbow, player) - 1);
        context.assertTrue(crossbow.get(DataComponents.CHARGED_PROJECTILES).contains(Items.SPECTRAL_ARROW), "Crossbow skips the empty held quiver");
        context.assertValueEqual(Quiver.contents(pack).get(1).getCount(), 1, "Crossbow spends the correct pocket");
        context.assertValueEqual(Quiver.Preview.of(pack).selected(), 2, "Preview follows the new largest pocket");
        pack.set(MeowFletching.POCKET_ORDER, PocketOrder.FIRST);
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        bow.getItem().releaseUsing(bow, context.getLevel(), player, bow.getUseDuration(player) - 20);
        context.assertValueEqual(Quiver.selection(pack), 2, "Sequential draw moves right after emptying a pocket");
        inventory.setItem(3, new ItemStack(MeowFletching.QUIVER));
        var other = inventory.getItem(3);
        Quiver.store(other, List.of(new ItemStack(Items.ARROW)));
        pack.set(MeowFletching.POCKET_ORDER, PocketOrder.MANUAL);
        context.assertTrue(player.getProjectile(bow).is(Items.ARROW), "An empty manually selected pocket falls back to another quiver");
        var secondPlayer = context.makeMockPlayer(GameType.SURVIVAL);
        context.assertTrue(secondPlayer.getAttachedOrElse(QuiverPriority.PREFERENCE, QuiverPriority.HOTBAR) == QuiverPriority.HOTBAR,
            "Priority belongs to the individual player");
        context.succeed();
    }

    @GameTest
    public void quiverSuppliesWeapons(GameTestHelper context) {
        var player = context.makeMockPlayer(GameType.SURVIVAL);
        var quiver = new ItemStack(MeowFletching.QUIVER);
        quiver.set(MeowFletching.POCKET, 0);
        var named = new ItemStack(Items.TIPPED_ARROW, 2);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Selected payload"));
        Quiver.store(quiver, List.of(new ItemStack(MeowFletching.FEATHERED, 3), named, ItemStack.EMPTY));
        player.getInventory().setItem(5, quiver);
        player.getInventory().setItem(1, new ItemStack(Items.ARROW, 4));
        var bow = new ItemStack(Items.BOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        context.assertTrue(player.getProjectile(bow).getItem() == MeowFletching.FEATHERED, "Selected quiver beats loose arrows");
        bow.getItem().releaseUsing(bow, context.getLevel(), player, bow.getUseDuration(player) - 1);
        context.assertValueEqual(Quiver.contents(quiver).get(0).getCount(), 3, "Cancelled short draw costs no ammo");
        bow.getItem().releaseUsing(bow, context.getLevel(), player, bow.getUseDuration(player) - 20);
        context.assertValueEqual(Quiver.contents(quiver).get(0).getCount(), 2, "Bow consumes exactly one selected arrow");
        Quiver.cycle(player);
        var crossbow = new ItemStack(Items.CROSSBOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, crossbow);
        crossbow.getItem().use(context.getLevel(), player, InteractionHand.MAIN_HAND);
        crossbow.getItem().onUseTick(context.getLevel(), player, crossbow, crossbow.getUseDuration(player) - CrossbowItem.getChargeDuration(crossbow, player) - 1);
        Quiver.cycle(player);
        var charge = crossbow.get(DataComponents.CHARGED_PROJECTILES);
        context.assertTrue(charge != null && charge.contains(Items.TIPPED_ARROW), "Switching quiver pockets keeps the loaded bolt");
        context.assertTrue(ItemStack.isSameItemSameComponents(named, charge.items().getFirst().create()), "The charge preserves the arrow's components");
        context.assertValueEqual(Quiver.contents(quiver).get(1).getCount(), 1, "Crossbow loads exactly once");
        context.assertTrue(player.getProjectile(bow).getItem() == Items.ARROW, "An empty pocket falls back to loose arrows");
        context.succeed();
    }

    @GameTest
    public void flightAndImpact(GameTestHelper context) {
        Level world = context.getLevel();
        for (Item weapon : new Item[]{Items.BOW, Items.CROSSBOW}) {
            float speed = weapon == Items.BOW ? 3.0f : 3.15f;
            for (ArrowParts parts : ArrowParts.values()) {
                context.assertTrue(((ProjectileWeaponItem) weapon).getAllSupportedProjectiles().test(new ItemStack(parts.item)),
                    "Weapon must accept " + parts.item);
                var shot = new TestShot(world, parts.item, weapon);
                var vanilla = new TestShot(world, Items.ARROW, weapon);
                Vec3 expected = vanilla.sample(speed, parts.feathered ? 1 : 2);
                if (!parts.feathered) expected = expected.scale(0.75);
                context.assertTrue(expected.distanceToSqr(shot.sample(speed, 1)) < 0.000000001,
                    "Wrong speed or spread for " + parts.item);
                for (boolean crit : new boolean[]{false, true}) {
                    float baseline = vanilla.hit(world, speed, crit);
                    float damage = shot.hit(world, speed, crit);
                    context.assertValueEqual(damage, parts.tipped ? baseline : baseline * 0.5f,
                        "Wrong damage for " + parts.item + " with " + weapon);
                }
            }
        }
        context.succeed();
    }

    @GameTest
    public void projectileAppearanceSurvivesReload(GameTestHelper context) {
        for (ArrowParts part : ArrowParts.values()) {
            Arrow arrow = new TestShot(context.getLevel(), part.item, Items.BOW);
            context.assertTrue(((ArrowAppearance) arrow).meow$visibleArrow() == part, "New arrow " + part);
            var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, context.getLevel().registryAccess());
            arrow.saveWithoutId(saved);
            var restored = new Arrow(EntityTypes.ARROW, context.getLevel());
            restored.load(TagValueInput.create(ProblemReporter.DISCARDING, context.getLevel().registryAccess(), saved.buildResult()));
            context.assertTrue(((ArrowAppearance) restored).meow$visibleArrow() == part, "Restored arrow " + part);
        }
        context.succeed();
    }

    private static final class TestShot extends Arrow {
        TestShot(Level world, Item arrow, Item weapon) {
            super(world, 0, 64, 0, new ItemStack(arrow), new ItemStack(weapon));
        }

        Vec3 sample(float speed, float spread) {
            random.setSeed(42);
            shoot(1, 0, 0, speed, spread);
            return getDeltaMovement();
        }

        float hit(Level world, float speed, boolean critical) {
            sample(speed, 0);
            setCritArrow(critical);
            LivingEntity target = new Cow(EntityTypes.COW, world);
            target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
            target.setHealth(100);
            float health = target.getHealth();
            onHitEntity(new EntityHitResult(target));
            return health - target.getHealth();
        }
    }
}
