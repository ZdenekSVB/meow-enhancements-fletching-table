package dev.meow.fletching;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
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
        menu.getSlot(0).set(new ItemStack(MeowFletching.FEATHERED, 3));
        menu.getSlot(1).set(new ItemStack(Items.FLINT));
        context.assertFalse(menu.clickMenuButton(player, 0), "Three arrows cannot consume one whole flint");
        context.assertValueEqual(menu.getSlot(0).getItem().getCount(), 3, "Rejected batch keeps every input");
        menu.getSlot(0).set(new ItemStack(MeowFletching.FEATHERED, 4));
        menu.getSlot(3).set(new ItemStack(Items.ARROW, 61));
        context.assertFalse(menu.clickMenuButton(player, 0), "Insufficient output space must preserve inputs");
        context.assertValueEqual(menu.getSlot(1).getItem().getCount(), 1, "Rejected batch keeps its flint");
        context.succeed();
    }

    private static void checkCraft(GameTestHelper context, FletchingMenu menu, net.minecraft.world.entity.player.Player player,
                                   Item base, int bases, Item tip, int tips, Item feather, int feathers,
                                   Item product, int count) {
        menu.getSlot(0).set(base == null ? ItemStack.EMPTY : new ItemStack(base, bases));
        menu.getSlot(1).set(tip == null ? ItemStack.EMPTY : new ItemStack(tip, tips));
        menu.getSlot(2).set(feather == null ? ItemStack.EMPTY : new ItemStack(feather, feathers));
        menu.getSlot(3).set(ItemStack.EMPTY);
        context.assertTrue(menu.clickMenuButton(player, 0), "Recipe should craft " + product);
        ItemStack output = menu.getSlot(3).getItem();
        context.assertTrue((output.getItem() == product) && output.getCount() == count, "Wrong yield for " + product);
        for (int i = 0; i < 3; i++) context.assertTrue(menu.getSlot(i).getItem().isEmpty(), "Unpaid input " + i);
        context.assertFalse(menu.clickMenuButton(player, 0), "Replayed craft must not duplicate the output");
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
        menu.getSlot(0).set(new ItemStack(Items.STICK));
        context.assertTrue(menu.clickMenuButton(player, 0), "Table should create shafts");
        player.closeContainer();
        context.assertTrue(player.getInventory().countItem(MeowFletching.WOODEN) == 4, "Closing must return paid output");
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
            ArrowParts expected = part == ArrowParts.COMPLETE ? null : part;
            context.assertTrue(((ArrowAppearance) arrow).meow$visibleArrow() == expected, "New arrow " + part);
            var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, context.getLevel().registryAccess());
            arrow.saveWithoutId(saved);
            var restored = new Arrow(EntityType.ARROW, context.getLevel());
            restored.load(TagValueInput.create(ProblemReporter.DISCARDING, context.getLevel().registryAccess(), saved.buildResult()));
            context.assertTrue(((ArrowAppearance) restored).meow$visibleArrow() == expected, "Restored arrow " + part);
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
            LivingEntity target = new Cow(EntityType.COW, world);
            target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
            target.setHealth(100);
            float health = target.getHealth();
            onHitEntity(new EntityHitResult(target));
            return health - target.getHealth();
        }
    }
}
