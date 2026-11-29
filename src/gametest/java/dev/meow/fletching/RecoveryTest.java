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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.inventory.ContainerInput;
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
        var menu = new FletchingMenu(1, player.getInventory());
        var base = menu.getSlot(FletchingMenu.SHAFT);
        var tip = menu.getSlot(FletchingMenu.TIP);
        var feather = menu.getSlot(FletchingMenu.FEATHER);
        var output = menu.getSlot(FletchingMenu.OUTPUT);
        test.assertTrue(base.isActive() && !tip.isActive() && !feather.isActive() && !output.isActive(), "Only the starter slot opens");
        menu.setCarried(new ItemStack(Items.FLINT));
        menu.clicked(FletchingMenu.TIP, 0, ContainerInput.PICKUP, player);
        test.assertTrue(!tip.hasItem() && !menu.getCarried().isEmpty(), "Hidden slots reject clicks");
        menu.clicked(FletchingMenu.SHAFT, 0, ContainerInput.PICKUP, player);
        test.assertTrue(menu.shapingHead() && output.getItem().is(MeowFletching.FLINT_POINT), "Flint in the starter makes four heads");
        menu.clicked(FletchingMenu.OUTPUT, 0, ContainerInput.PICKUP, player);
        test.assertTrue(menu.getCarried().getCount() == 4 && !base.hasItem() && !output.isActive(), "Taking the result pays the central ingredient");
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
        test.assertFalse(base.mayPlace(menu.getCarried()), "Fully upgraded wood arrow has nothing left to do in Ammo");
        test.succeed();
    }

    @GameTest
    public void grindstoneArrowActions(GameTestHelper test) {
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(1, 3, 1));
        level.setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.GRINDSTONE.defaultBlockState());
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false);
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
        var stick = inventory.getNonEquipmentItems().stream().filter(i -> i.is(shaft.item)).findFirst().orElseThrow();
        test.assertTrue(ItemStack.matches(ammo, player.getItemInHand(hand)) && ShaftUpgrade.RIFT_STRIKE.active(stick)
            && !stick.has(MeowFletching.BOOSTED_FLIGHT) && ArrowInlays.of(stick).level(ArrowInlays.Kind.AMETHYST) == 1
            && inventory.countItem(MeowFletching.PIERCING_POINT) == 1 && inventory.countItem(MeowFletching.BOOSTED_FLETCHING) == 1,
            "One arrow becomes its exact three components and upgrades stay on the shaft");
        var menu = new net.minecraft.world.inventory.GrindstoneMenu(2, inventory);
        for (int i : new int[]{0, 1}) {
            menu.setCarried(ammo.copyWithCount(3));
            menu.clicked(i, 0, ContainerInput.PICKUP, player);
            test.assertTrue(menu.getSlot(i).getItem().getCount() == 1 && menu.getCarried().getCount() == 2, "Each input accepts one enchanted arrow");
            menu.setCarried(ItemStack.EMPTY);
            menu.clicked(2, 0, ContainerInput.PICKUP, player);
            var result = menu.getCarried();
            test.assertTrue(result.is(ammo.getItem()) && !result.has(MeowFletching.ATTUNED) && !result.hasFoil()
                && result.has(MeowFletching.BOOSTED_FLIGHT) && ArrowInlays.of(result).equals(ArrowInlays.of(ammo))
                && result.getHoverName().equals(ammo.getHoverName()) && !menu.getSlot(i).hasItem(),
                "Grinding removes only enchantment and consumes input");
        }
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

    private static void strike(ServerLevel level, Cow cow, ItemStack ammo, ItemStack bow, Arrow.Pickup pickup) {
        cow.damageCooldownTime = 0;
        if (cow.getHealth() > 1) cow.setHealth(cow.getMaxHealth());
        var shot = new Arrow(level, cow.getX() - 1, cow.getY() + 1, cow.getZ(), ammo.copy(), bow.copy()) {
            void hit() { onHitEntity(new EntityHitResult(cow, cow.position().add(-0.4, 1, 0))); }
        };
        shot.setDeltaMovement(0.7, 0, 0);
        shot.pickup = pickup;
        shot.getRandom().setSeed(42);
        shot.hit();
    }
}
