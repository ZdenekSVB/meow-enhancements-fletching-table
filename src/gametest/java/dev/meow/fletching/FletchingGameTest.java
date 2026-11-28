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

    private static void checkCraft(GameTestHelper context, FletchingMenu menu, net.minecraft.world.entity.player.Player player,
                                   Item base, int bases, Item tip, int tips, Item feather, int feathers,
                                   Item product, int count) {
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
        menu.setCarried(new ItemStack(MeowFletching.QUIVER));
        menu.clicked(HOLDER, 0, ContainerInput.PICKUP, player);
        menu.setCarried(new ItemStack(Items.ARROW, 49));
        menu.clicked(FIRST_POCKET, 0, ContainerInput.PICKUP, player);
        context.assertFalse(menu.clickMenuButton(player, FIRST_LAYOUT + 2), "Cannot squeeze 49 arrows into 48 spaces");
        context.assertValueEqual(Quiver.contents(menu.quiver()).getFirst().getCount(), 49, "Rejected change keeps arrows");
        menu.clicked(FIRST_POCKET, 1, ContainerInput.PICKUP, player);
        context.assertValueEqual(menu.getCarried().getCount(), 25, "Withdraw half of pocket");
        menu.setCarried(ItemStack.EMPTY);
        context.assertTrue(menu.clickMenuButton(player, FIRST_LAYOUT + 2), "24 arrows fit divided layout");
        context.assertValueEqual(menu.getSlot(FIRST_POCKET).getItem().getCount(), 16, "First compartment cap");
        context.assertValueEqual(menu.getSlot(FIRST_POCKET + 1).getItem().getCount(), 8, "Remainder moves to the second pocket");
        menu.setCarried(new ItemStack(Items.SPECTRAL_ARROW, 20));
        menu.clicked(FIRST_POCKET + 2, 0, ContainerInput.PICKUP, player);
        context.assertValueEqual(menu.getCarried().getCount(), 4, "Excess stays on cursor");
        context.assertFalse(menu.clickMenuButton(player, FIRST_LAYOUT), "Different arrow types cannot merge");
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(FIRST_POCKET + 2, 0, ContainerInput.QUICK_MOVE, player);
        context.assertValueEqual(player.getInventory().countItem(Items.SPECTRAL_ARROW), 16, "Withdrawal reaches inventory");
        context.assertTrue(menu.clickMenuButton(player, FIRST_LAYOUT), "Compatible pockets can merge");
        menu.clicked(HOLDER, 0, ContainerInput.PICKUP, player);
        context.assertValueEqual(Quiver.contents(menu.getCarried()).getFirst().getCount(), 24, "Removing a quiver preserves its contents");
        menu.setCarried(ItemStack.EMPTY);
        menu.clickMenuButton(player, ARROWS_TAB);
        context.assertValueEqual(menu.getSlot(OUTPUT).getItem().getCount(), 4, "Switching tabs preserves unfinished crafting");
        context.succeed();
    }

    @GameTest
    public void quiverLayoutsAndLegacyItems(GameTestHelper context) {
        var quiver = new ItemStack(MeowFletching.QUIVER);
        var named = new ItemStack(Items.TIPPED_ARROW, 8);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Saved arrow"));
        quiver.set(MeowFletching.POCKET, 2);
        Quiver.store(quiver, List.of(new ItemStack(Items.ARROW, 16), ItemStack.EMPTY, named));
        context.assertValueEqual(Quiver.slots(quiver), 3, "Existing divided quivers keep three compartments");
        context.assertValueEqual(Quiver.selection(quiver), 2, "Existing selection survives");
        context.assertTrue(Quiver.changeLayout(quiver, 4), "Can split three old pockets into four");
        var preview = (Quiver.Preview) quiver.getTooltipImage().orElseThrow();
        context.assertValueEqual(preview.pockets().size(), 4, "Tooltip includes empty compartments");
        context.assertTrue(ItemStack.matches(preview.pockets().get(preview.selected()), named), "Selection follows the actual saved ammunition");
        context.assertValueEqual(preview.pockets().getFirst().getCount(), 8, "Four-pocket capacity");
        context.assertTrue(Quiver.changeLayout(quiver, 2), "Fits into two compartments");
        context.assertValueEqual(Quiver.capacity(quiver), 32, "Two-pocket capacity");
        context.assertFalse(Quiver.changeLayout(quiver, 1), "Incompatible arrow stacks cannot merge");

        var single = new ItemStack(MeowFletching.QUIVER);
        Quiver.store(single, List.of(new ItemStack(Items.ARROW, 64)));
        context.assertValueEqual(Quiver.slots(single), 1, "An old single quiver stays single");
        context.assertTrue(Quiver.changeLayout(single, 2), "64 arrows fit in two compartments");
        context.assertValueEqual(Quiver.contents(single).get(1).getCount(), 32, "Exactly two full stacks");
        context.assertFalse(Quiver.changeLayout(single, 3), "Reject a layout that only holds 48");
        context.assertFalse(Quiver.changeLayout(single, 4), "Reject a layout that only holds 32");
        context.assertTrue(Quiver.changeLayout(single, 1), "Can combine 32 + 32");
        context.assertValueEqual(Quiver.contents(single).getFirst().getCount(), 64, "All arrows returned to one pocket");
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
