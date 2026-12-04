package dev.meow.fletching;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class RecoveryTest {
    @GameTest
    public void expandingAmmoSlots(GameTestHelper test) {
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var menu = FletchingGameTest.equipped(test, player);
        var base = menu.getSlot(FletchingMenu.SHAFT);
        var tip = menu.getSlot(FletchingMenu.TIP);
        var feather = menu.getSlot(FletchingMenu.FEATHER);
        var output = menu.getSlot(FletchingMenu.OUTPUT);
        test.assertTrue(base.isActive() && !tip.isActive() && !feather.isActive() && !output.isActive(), "Only the starter slot opens");
        menu.setCarried(new ItemStack(Items.FLINT));
        menu.clicked(FletchingMenu.TIP, 0, ContainerInput.PICKUP, player);
        test.assertTrue(!tip.hasItem() && !menu.getCarried().isEmpty(), "Hidden slots reject clicks");
        menu.clicked(FletchingMenu.SHAFT, 0, ContainerInput.PICKUP, player);
        test.assertTrue(!base.hasItem() && menu.getCarried().is(Items.FLINT), "Ammo starts with a shaft only");
        menu.clickMenuButton(player, FletchingMenu.PARTS_TAB);
        menu.clicked(FletchingMenu.CUT_SLOT, 0, ContainerInput.PICKUP, player);
        test.assertTrue(menu.shapingHead() && output.getItem().is(MeowFletching.FLINT_POINT), "Flint in the starter makes four heads");
        menu.clicked(FletchingMenu.OUTPUT, 0, ContainerInput.PICKUP, player);
        test.assertTrue(menu.getCarried().getCount() == 4 && !menu.getSlot(FletchingMenu.CUT_SLOT).hasItem() && !output.hasItem(), "Taking the result pays the central ingredient");
        menu.clickMenuButton(player, FletchingMenu.ARROWS_TAB);
        base.set(new ItemStack(Items.STICK));
        test.assertTrue(tip.isActive() && feather.isActive(), "A shaft opens both assembly slots");
        base.set(new ItemStack(Items.ARROW));
        test.assertTrue(!tip.isActive() && feather.isActive() && !feather.mayPlace(new ItemStack(Items.FEATHER)),
            "A finished arrow offers only a better feather");
        feather.set(new ItemStack(MeowFletching.BOOSTED_FLETCHING, 2));
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(FletchingMenu.OUTPUT, 0, ContainerInput.PICKUP, player);
        test.assertTrue(menu.getCarried().has(MeowFletching.BOOSTED_FLIGHT) && !base.hasItem() && feather.isActive() && feather.hasItem(),
            "Upgraded arrow consumes one feather and remaining feathers are accessible");
        test.assertTrue(base.mayPlace(menu.getCarried()), "Wind vanes can be replaced by tide vanes");
        test.succeed();
    }

    @GameTest
    public void grindstoneArrowActions(GameTestHelper test) {
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(1, 3, 1));
        level.setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.GRINDSTONE.defaultBlockState());
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos).add(0, 0, 0.5), net.minecraft.core.Direction.SOUTH, pos, false);
        var ammo = ArrowInlays.apply(ShaftUpgrade.RIFT_STRIKE.upgrade(new ItemStack(ArrowParts.END_PIERCING.item)).result(),
            new ItemStack(Items.AMETHYST_SHARD)).result();
        ammo.set(MeowFletching.BOOSTED_FLIGHT, Unit.INSTANCE);
        ammo.set(DataComponents.CUSTOM_NAME, Component.literal("Keep the shaft"));
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        player.setItemInHand(hand, ammo.copyWithCount(2));
        var use = net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.invoker();
        test.assertTrue(use.interact(player, level, hand, hit) == net.minecraft.world.InteractionResult.PASS, "Normal interaction opens the grinder");
        player.setShiftKeyDown(true);
        test.assertTrue(use.interact(player, level, hand, hit).consumesAction(), "Sneak-use dismantles");
        var shaft = ArrowParts.of(ArrowParts.Body.END, Items.AIR, false);
        var inventory = player.getInventory();
        var drops = level.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(1));
        test.assertTrue(drops.size() == 3 && drops.stream().allMatch(drop -> drop.getZ() > pos.getZ() + 1
            && drop.hasPickUpDelay() && drop.getItem().getCount() == 1), "All three parts fall in front with pickup delay");
        var stick = drops.stream().map(ItemEntity::getItem).filter(i -> i.is(shaft.item)).findFirst().orElseThrow();
        test.assertTrue(ItemStack.matches(ammo, player.getItemInHand(hand)) && ShaftUpgrade.RIFT_STRIKE.active(stick)
            && !stick.has(MeowFletching.BOOSTED_FLIGHT) && ArrowInlays.of(stick).level(ArrowInlays.Kind.AMETHYST) == 1
            && inventory.countItem(shaft.item) == 0 && inventory.countItem(MeowFletching.PIERCING_POINT) == 0
            && inventory.countItem(MeowFletching.BOOSTED_FLETCHING) == 0
            && drops.stream().anyMatch(drop -> drop.getItem().is(MeowFletching.PIERCING_POINT))
            && drops.stream().anyMatch(drop -> drop.getItem().is(MeowFletching.BOOSTED_FLETCHING)),
            "One arrow becomes its exact three components and upgrades stay on the shaft");
        var menu = new GrindstoneMenu(2, inventory);
        for (int i : new int[]{0, 1}) {
            int count = i == 0 ? 64 : 1;
            menu.setCarried(ammo.copyWithCount(count));
            menu.clicked(i, 0, ContainerInput.PICKUP, player);
            test.assertTrue(menu.getSlot(i).getItem().getCount() == count && menu.getCarried().isEmpty(), "A whole input stack fits");
            test.assertValueEqual(menu.getSlot(2).getItem().getCount(), count, "Preview shows the full batch");
            menu.clicked(2, 0, ContainerInput.PICKUP, player);
            var result = menu.getCarried();
            test.assertTrue(result.getCount() == count && result.is(ammo.getItem()) && !result.has(MeowFletching.ATTUNED) && !result.hasFoil()
                && result.has(MeowFletching.BOOSTED_FLIGHT) && ArrowInlays.of(result).equals(ArrowInlays.of(ammo))
                && result.getHoverName().equals(ammo.getHoverName()) && !menu.getSlot(i).hasItem(),
                "Grinding removes only enchantment and consumes input");
        }
        test.succeed();
    }

    private static int collectOrbValue(ServerLevel level, BlockPos pos) {
        int total = 0;
        for (var orb : level.getEntitiesOfClass(ExperienceOrb.class, new net.minecraft.world.phys.AABB(pos).inflate(1))) {
            var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            orb.saveWithoutId(saved);
            total += orb.getValue() * saved.buildResult().getIntOr("Count", 1);
            orb.discard();
        }
        return total;
    }

    @GameTest
    public void grindstonePatternRefund(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var pos = test.absolutePos(new BlockPos(1, 18, 1));
        var menu = new GrindstoneMenu(1, player.getInventory(), ContainerLevelAccess.create(level, pos));
        player.giveExperienceLevels(30);
        var table = FletchingGameTest.equipped(test, player);
        table.getSlot(FletchingMenu.FIRST_PATTERN_SLOT + ShaftUpgrade.CROSSWIND.shelfSlot).set(new ItemStack(MeowFletching.CROSSWIND_PATTERN));
        table.clickMenuButton(player, FletchingMenu.NEXT_PATTERN);
        table.getSlot(FletchingMenu.SHAFT).set(new ItemStack(Items.BREEZE_ROD));
        table.getSlot(FletchingMenu.UPGRADE_SLOT).set(new ItemStack(Items.LAPIS_LAZULI, ShaftUpgrade.INGREDIENT_COUNT));
        table.clicked(FletchingMenu.OUTPUT, 0, ContainerInput.PICKUP, player);
        var attuned = table.getCarried();
        table.setCarried(ItemStack.EMPTY);
        test.assertTrue(attuned.getCount() == 4 && player.experienceLevel == 28, "The workbench charged one batch");
        var legacy = attuned.copyWithCount(64);
        legacy.remove(MeowFletching.ATTUNEMENT_REFUND);
        menu.getSlot(1).set(attuned);
        test.assertTrue(menu.getSlot(2).hasItem() && !menu.getSlot(2).getItem().has(MeowFletching.ATTUNEMENT_REFUND),
            "Clean output has no refund credit");
        test.assertValueEqual(collectOrbValue(level, pos), 0, "Preview pays nothing");
        menu.clicked(2, 0, ContainerInput.PICKUP, player);
        test.assertValueEqual(collectOrbValue(level, pos), 26, "Four pattern-only shafts refund one eighth of the 209 XP paid at level thirty");
        menu.getSlot(1).set(menu.getCarried());
        menu.setCarried(ItemStack.EMPTY);
        test.assertFalse(menu.getSlot(2).hasItem(), "Clean shafts cannot pay a second time");
        menu.getSlot(1).set(ItemStack.EMPTY);
        menu.getSlot(0).set(legacy);
        menu.clicked(2, 0, ContainerInput.PICKUP, player);
        test.assertValueEqual(collectOrbValue(level, pos), 32, "Older stacks use the minimum four-shaft batch price");
        menu.setCarried(ItemStack.EMPTY);
        menu.getSlot(1).set(ShaftUpgrade.CROSSWIND.upgrade(new ItemStack(Items.BREEZE_ROD)).result());
        menu.clicked(2, 0, ContainerInput.PICKUP, player);
        test.assertValueEqual(collectOrbValue(level, pos), 2, "A standard creative sample also produces visible pattern XP");
        test.succeed();
    }

    @GameTest
    public void grindstoneBatchQuickMove(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var pos = test.absolutePos(new BlockPos(1, 20, 1));
        var menu = new GrindstoneMenu(1, player.getInventory(), ContainerLevelAccess.create(level, pos));
        var shaft = ArrowParts.of(ArrowParts.Body.END, Items.AIR, false);
        player.giveExperienceLevels(2);
        var enchanted = ShaftUpgrade.RIFT_STRIKE.upgrade(new ItemStack(shaft.item, 2), player).result().copyWithCount(64);
        // Power I on a test item yields exactly one vanilla XP per piece.
        enchanted.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.POWER), 1);
        for (int i = 3; i < menu.slots.size(); i++) menu.getSlot(i).set(new ItemStack(Items.STONE, 64));
        menu.getSlot(3).set(enchanted.copy());
        menu.clicked(3, 0, ContainerInput.QUICK_MOVE, player);
        test.assertTrue(ItemStack.matches(enchanted, menu.getSlot(0).getItem()), "Shift-click loads 64 attuned shafts");
        menu.getSlot(3).set(new ItemStack(Items.STONE, 64));
        menu.getSlot(1).set(new ItemStack(Items.IRON_AXE));
        test.assertTrue(!menu.getSlot(2).hasItem() && ItemStack.matches(enchanted, menu.getSlot(0).getItem()), "Mixed inputs cannot consume a batch");
        menu.getSlot(1).set(ItemStack.EMPTY);
        var clean = menu.getSlot(2).getItem().copy();
        test.assertTrue(clean.getCount() == 64 && !clean.has(MeowFletching.ATTUNED) && !clean.isEnchanted(), "All shafts lose their pattern and ordinary enchantment");

        menu.getSlot(38).set(clean.copyWithCount(61));
        menu.clicked(2, 0, ContainerInput.QUICK_MOVE, player);
        test.assertTrue(ItemStack.matches(clean, menu.getSlot(38).getItem())
            && ItemStack.matches(enchanted.copyWithCount(61), menu.getSlot(0).getItem())
            && ItemStack.matches(clean.copyWithCount(61), menu.getSlot(2).getItem()), "Three fit and 61 stay enchanted");
        test.assertValueEqual(collectOrbValue(level, pos), 6, "Three transferred shafts refund three pattern XP plus three vanilla XP");
        menu.clicked(2, 0, ContainerInput.QUICK_MOVE, player);
        test.assertTrue(menu.getSlot(0).getItem().getCount() == 61
            && level.getEntitiesOfClass(ExperienceOrb.class, new net.minecraft.world.phys.AABB(pos).inflate(1)).isEmpty(),
            "Retry with no free space consumes nothing and grants no XP");
        menu.getSlot(3).set(ItemStack.EMPTY);
        menu.clicked(2, 0, ContainerInput.QUICK_MOVE, player);
        test.assertTrue(ItemStack.matches(clean.copyWithCount(61), menu.getSlot(3).getItem())
            && !menu.getSlot(0).hasItem() && !menu.getSlot(2).hasItem(), "Freeing space transfers the remainder exactly once");
        test.assertValueEqual(collectOrbValue(level, pos), 122, "The remaining shafts each pay one pattern and one vanilla XP");
        test.succeed();
    }

    @GameTest
    public void quiverInventoryClicks(GameTestHelper test) {
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var menu = player.inventoryMenu;
        var quiver = new ItemStack(MeowFletching.QUIVER);
        Quiver.changeLayout(quiver, 4);
        var ammo = new ItemStack(Items.ARROW, 25);
        ammo.set(DataComponents.CUSTOM_NAME, Component.literal("Test batch"));
        Quiver.store(quiver, List.of(ItemStack.EMPTY, ammo.copyWithCount(5), new ItemStack(Items.SPECTRAL_ARROW), new ItemStack(Items.ARROW)));
        menu.getSlot(9).set(quiver);
        menu.setCarried(ammo.copy());
        menu.clicked(9, 0, ContainerInput.PICKUP, player);
        test.assertTrue(menu.getCarried().isEmpty() && ItemStack.matches(Quiver.contents(quiver).get(0), ammo.copyWithCount(14))
            && Quiver.contents(quiver).get(1).getCount() == 16, "Cursor arrows top up a matching pocket before an empty one");
        menu.clicked(9, 0, ContainerInput.PICKUP, player);
        menu.getSlot(10).set(ammo.copy());
        menu.clicked(10, 0, ContainerInput.PICKUP, player);
        test.assertTrue(ItemStack.matches(menu.getSlot(10).getItem(), ammo.copyWithCount(23)) && Quiver.contents(menu.getCarried()).get(0).getCount() == 16,
            "A carried quiver accepts only the two remaining matching arrows");
        menu.clicked(10, 0, ContainerInput.PICKUP, player);
        test.assertValueEqual(menu.getSlot(10).getItem().getCount(), 23, "Full matching pockets do not consume anything on retry");
        menu.clicked(9, 0, ContainerInput.PICKUP, player);
        menu.setCarried(ammo.copy());
        menu.clicked(9, 0, ContainerInput.PICKUP, player);
        test.assertTrue(ItemStack.matches(menu.getCarried(), ammo) && Quiver.isQuiver(menu.getSlot(9).getItem()),
            "Full target leaves cursor intact");
        test.succeed();
    }

    @GameTest
    public void withdrawSelectedQuiverPocket(GameTestHelper test) {
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var menu = player.inventoryMenu;
        var quiver = new ItemStack(MeowFletching.ECHO_QUIVER);
        Quiver.changeLayout(quiver, 4);
        var named = new ItemStack(Items.ARROW);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Marked arrows"));
        Quiver.store(quiver, List.of(ItemStack.EMPTY, new ItemStack(Items.SPECTRAL_ARROW, 70), named.copyWithCount(100)));
        menu.setCarried(quiver);

        menu.clicked(9, 1, ContainerInput.PICKUP, player);
        test.assertTrue(menu.getCarried() == quiver && !menu.getSlot(9).hasItem(), "An empty manual pocket never falls back to other ammunition");
        Quiver.cycle(quiver, true);
        Quiver.cycle(quiver, true);
        menu.clicked(5, 1, ContainerInput.PICKUP, player);
        test.assertTrue(!menu.getSlot(5).hasItem() && Quiver.contents(quiver).get(2).getCount() == 100, "Armor slots cannot consume arrows");
        menu.clicked(9, 1, ContainerInput.PICKUP, player);
        test.assertTrue(ItemStack.matches(menu.getSlot(9).getItem(), named.copyWithCount(64))
            && Quiver.contents(quiver).get(2).getCount() == 36, "One legal stack with its data leaves the selected oversized pocket");

        quiver.set(MeowFletching.POCKET_ORDER, PocketOrder.FULLEST);
        menu.clicked(10, 1, ContainerInput.PICKUP, player);
        test.assertTrue(ItemStack.matches(menu.getSlot(10).getItem(), new ItemStack(Items.SPECTRAL_ARROW, 64))
            && Quiver.selection(quiver) == 2, "Fullest withdraws from the largest pocket and recomputes its priority");
        quiver.set(MeowFletching.POCKET_ORDER, PocketOrder.FIRST);
        menu.clicked(11, 1, ContainerInput.PICKUP, player);
        test.assertTrue(ItemStack.matches(menu.getSlot(11).getItem(), new ItemStack(Items.SPECTRAL_ARROW, 6))
            && Quiver.selection(quiver) == 2, "In order empties the first nonempty pocket without mixing arrow types");
        menu.clicked(12, 1, ContainerInput.PICKUP, player);
        menu.clicked(13, 1, ContainerInput.PICKUP, player);
        test.assertTrue(ItemStack.matches(menu.getSlot(12).getItem(), named.copyWithCount(36)) && !menu.getSlot(13).hasItem()
            && Quiver.contents(quiver).stream().allMatch(ItemStack::isEmpty) && menu.getCarried() == quiver,
            "The last stack is available exactly once and the empty quiver stays on the cursor");
        menu.clicked(13, 0, ContainerInput.PICKUP, player);
        test.assertTrue(menu.getCarried().isEmpty() && Quiver.isQuiver(menu.getSlot(13).getItem()), "Left click places the quiver normally");
        test.succeed();
    }

    @GameTest
    public void brokenArrowSalvage(GameTestHelper test) {
        var random = RandomSource.create(7563);
        int[] expected = {20, 60, 90, 100};
        for (var material : HeadMaterial.values()) for (boolean boosted : new boolean[]{false, true}) {
            var parts = ArrowParts.of(ArrowParts.Body.WOOD, material.point(HeadShape.BARBED), true);
            var stack = new ItemStack(parts.item);
            if (boosted) stack.set(MeowFletching.BOOSTED_FLIGHT, Unit.INSTANCE);
            int heads = 0, feathers = 0, both = 0;
            for (int i = 0; i < 10000; i++) {
                var drops = EmbeddedArrows.salvage(parts, stack, random);
                if (drops.stream().anyMatch(s -> s.is(parts.tip))) heads++;
                if (drops.stream().anyMatch(s -> s.is(boosted ? MeowFletching.BOOSTED_FLETCHING : MeowFletching.FLETCHING))) feathers++;
                if (drops.size() == 2) both++;
            }
            int head = expected[material.ordinal()], feather = boosted ? 50 : 20;
            test.assertTrue(Math.abs(heads - 100 * head) < 175 && Math.abs(feathers - 100 * feather) < 175
                && Math.abs(both - head * feather) < 175, "Independent salvage rolls for " + material + " boosted=" + boosted);
        }
        var bare = new ItemStack(MeowFletching.WOODEN);
        test.assertTrue(EmbeddedArrows.salvage(ArrowParts.appearance(bare.getItem()), bare, random).isEmpty(), "Broken bare shaft yields nothing");
        test.succeed();
    }

    @GameTest
    public void arrowGrazingDistance(GameTestHelper test) {
        var level = test.getLevel();
        var cow = new Cow(EntityTypes.COW, level);
        cow.setPos(Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(1, 28, 1))));
        cow.setNoGravity(true);
        cow.setNoAi(true);
        level.addFreshEntity(cow);
        var center = cow.getBoundingBox().getCenter();
        var edge = cow.getBoundingBox().maxZ;
        for (double offset : new double[]{0.16, -0.02}) {
            var shot = new Arrow(level, center.x - 2, center.y, edge + offset, new ItemStack(ArrowParts.END_COMPLETE.item), null);
            shot.tickCount = 20;
            shot.setNoGravity(true);
            shot.setDeltaMovement(3, 0, 0);
            level.addFreshEntity(shot);
            float health = cow.getHealth();
            shot.tick();
            test.assertTrue((cow.getHealth() < health) == (offset < 0), "An arrow misses just outside and hits just inside the flank");
            shot.discard();
        }
        cow.discard();
        test.succeed();
    }

    @GameTest
    public void arrowsOnMobDeath(GameTestHelper test) {
        var level = test.getLevel();
        var pos = Vec3.atCenterOf(test.absolutePos(new BlockPos(2, 12, 2)));
        var target = new Cow(EntityTypes.COW, level);
        target.setPos(pos);
        level.addFreshEntity(target);
        var intact = ArrowInlays.apply(new ItemStack(ArrowParts.END_COMPLETE.item), new ItemStack(Items.RESIN_CLUMP)).result();
        intact.set(DataComponents.CUSTOM_NAME, Component.literal("Keep my upgrades"));
        var bow = new ItemStack(Items.BOW);
        var infinity = bow.copy();
        infinity.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.INFINITY), 1);
        strike(level, target, intact, infinity, Arrow.Pickup.ALLOWED);
        strike(level, target, intact, bow, Arrow.Pickup.CREATIVE_ONLY);
        test.assertValueEqual(target.getArrowCount(), 0, "Vanilla stuck-arrow decorations do not leak onto the mob");
        test.assertFalse(target.hasAttached(EmbeddedArrows.MARKS), "Infinity and creative arrows have no recoverable marks");
        strike(level, target, intact, bow, Arrow.Pickup.ALLOWED);
        var broken = new ItemStack(ArrowParts.of(ArrowParts.Body.WOOD, HeadMaterial.NETHERITE.point(HeadShape.BARBED), false).item);
        // Reset the projectile RNG to the same seed for every shot. Its first survival roll is above 20.
        strike(level, target, broken, bow, Arrow.Pickup.ALLOWED);
        test.assertValueEqual(target.getAttachedOrElse(EmbeddedArrows.MARKS, List.of()).size(), 1, "Only intact arrows are visible");
        test.assertTrue(level.getEntitiesOfClass(ItemEntity.class, target.getBoundingBox().inflate(1)).isEmpty(), "No loot while the mob lives");
        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        target.saveWithoutId(saved);
        target.discard();
        var restored = new Cow(EntityTypes.COW, level);
        restored.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
        level.addFreshEntity(restored);
        test.assertValueEqual(restored.getAttachedOrElse(EmbeddedArrows.MARKS, List.of()).size(), 1, "Embedded arrow survives save/load");
        restored.setHealth(1);
        strike(level, restored, intact, bow, Arrow.Pickup.ALLOWED);
        test.assertTrue(restored.isDeadOrDying(), "Last shot was lethal");
        var drops = level.getEntitiesOfClass(ItemEntity.class, restored.getBoundingBox().inflate(1));
        int arrows = 0, heads = 0;
        for (var drop : drops) {
            var stack = drop.getItem();
            if (ItemStack.isSameItemSameComponents(stack, intact)) arrows += stack.getCount();
            if (stack.is(HeadMaterial.NETHERITE.point(HeadShape.BARBED))) heads += stack.getCount();
            test.assertFalse(stack.is(broken.getItem()) || stack.is(MeowFletching.FLETCHING), "Broken unfletched arrow only leaves its head");
        }
        test.assertTrue(arrows == 2 && heads == 1, "Both paid whole arrows and one exact head drop once: " + arrows + ", " + heads);
        test.succeed();
    }

    @GameTest
    public void survivalAndDeathDropsForEachShaft(GameTestHelper test) {
        var level = test.getLevel();
        var origin = Vec3.atCenterOf(test.absolutePos(new BlockPos(1, 2, 1)));
        var bow = new ItemStack(Items.BOW);
        for (var body : ArrowParts.Body.values()) {
            var plain = new ItemStack(ArrowParts.of(body, HeadShape.BASIC.point(), true).item);
            var resin = ArrowInlays.apply(plain, new ItemStack(Items.RESIN_CLUMP)).result();
            for (var ammo : List.of(plain, resin)) {
                var target = new Cow(EntityTypes.COW, level);
                target.setPos(origin);
                level.addFreshEntity(target);
                int trials = 250;
                var seeds = new java.util.Random(630217);
                for (int i = 0; i < trials; i++)
                    strike(level, target, ammo, bow, Arrow.Pickup.ALLOWED, seeds.nextLong());
                int whole = target.getAttachedOrElse(EmbeddedArrows.MARKS, List.of()).size();
                int rank = ArrowInlays.of(ammo).level(ArrowInlays.Kind.RESIN);
                int expected = rank > 0 ? 100 : body.recovery;
                test.assertTrue(expected == 100 ? whole == trials : Math.abs(whole * 100.0 / trials - expected) < 10,
                    body + " resin " + rank + " intact after entity impact: " + whole);
                target.kill(level);
                int returned = 0;
                for (var drop : level.getEntitiesOfClass(ItemEntity.class, target.getBoundingBox().inflate(1))) {
                    if (ItemStack.isSameItemSameComponents(drop.getItem(), ammo)) returned += drop.getItem().getCount();
                    drop.discard();
                }
                test.assertValueEqual(returned, whole, "Death drops exactly the marked whole arrows with their upgrades");
                com.mojang.logging.LogUtils.getLogger().info("Mob recovery {} resin {}: {}/{}", body, rank, returned, trials);
                target.discard();
            }
        }
        test.succeed();
    }

    private static void strike(ServerLevel level, Cow cow, ItemStack ammo, ItemStack bow, Arrow.Pickup pickup) {
        strike(level, cow, ammo, bow, pickup, 42);
    }

    private static void strike(ServerLevel level, Cow cow, ItemStack ammo, ItemStack bow, Arrow.Pickup pickup, long seed) {
        cow.damageCooldownTime = 0;
        if (cow.getHealth() > 1) cow.setHealth(cow.getMaxHealth());
        var shot = new Arrow(level, cow.getX() - 1, cow.getY() + 1, cow.getZ(), ammo.copy(), bow.copy()) {
            void hit() { onHitEntity(new EntityHitResult(cow, cow.position().add(-0.4, 1, 0))); }
        };
        shot.setDeltaMovement(0.7, 0, 0);
        shot.pickup = pickup;
        shot.getRandom().setSeed(seed);
        shot.hit();
    }
}
