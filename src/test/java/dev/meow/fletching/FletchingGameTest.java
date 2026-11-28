package dev.meow.fletching;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.minecraft.world.World;

public final class FletchingGameTest implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void materialEconomy(TestContext context) {
        var player = context.createMockPlayer(GameMode.SURVIVAL);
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
        menu.getSlot(0).setStack(new ItemStack(MeowFletching.FEATHERED, 3));
        menu.getSlot(1).setStack(new ItemStack(Items.FLINT));
        context.assertFalse(menu.onButtonClick(player, 0), "Three arrows cannot consume one whole flint");
        context.assertEquals(menu.getSlot(0).getStack().getCount(), 3, "Rejected batch keeps every input");
        menu.getSlot(0).setStack(new ItemStack(MeowFletching.FEATHERED, 4));
        menu.getSlot(3).setStack(new ItemStack(Items.ARROW, 61));
        context.assertFalse(menu.onButtonClick(player, 0), "Insufficient output space must preserve inputs");
        context.assertEquals(menu.getSlot(1).getStack().getCount(), 1, "Rejected batch keeps its flint");
        context.complete();
    }

    private static void checkCraft(TestContext context, FletchingMenu menu, net.minecraft.entity.player.PlayerEntity player,
                                   Item base, int bases, Item tip, int tips, Item feather, int feathers,
                                   Item product, int count) {
        menu.getSlot(0).setStack(base == null ? ItemStack.EMPTY : new ItemStack(base, bases));
        menu.getSlot(1).setStack(tip == null ? ItemStack.EMPTY : new ItemStack(tip, tips));
        menu.getSlot(2).setStack(feather == null ? ItemStack.EMPTY : new ItemStack(feather, feathers));
        menu.getSlot(3).setStack(ItemStack.EMPTY);
        context.assertTrue(menu.onButtonClick(player, 0), "Recipe should craft " + product);
        ItemStack output = menu.getSlot(3).getStack();
        context.assertTrue(output.isOf(product) && output.getCount() == count, "Wrong yield for " + product);
        for (int i = 0; i < 3; i++) context.assertTrue(menu.getSlot(i).getStack().isEmpty(), "Unpaid input " + i);
        context.assertFalse(menu.onButtonClick(player, 0), "Replayed craft must not duplicate the output");
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void opensVanillaTable(TestContext context) {
        var pos = new BlockPos(1, 1, 1);
        context.setBlockState(pos, Blocks.FLETCHING_TABLE);
        var player = context.createMockCreativeServerPlayerInWorld();
        player.setPosition(Vec3d.ofCenter(context.getAbsolutePos(pos)).add(1, 0, 0));
        context.useBlock(pos, player);
        context.assertTrue(player.currentScreenHandler instanceof FletchingMenu, "Use should open the fletching table");
        var menu = (FletchingMenu) player.currentScreenHandler;
        menu.getSlot(0).setStack(new ItemStack(Items.STICK));
        context.assertTrue(menu.onButtonClick(player, 0), "Table should create shafts");
        player.closeHandledScreen();
        context.assertTrue(player.getInventory().count(MeowFletching.WOODEN) == 4, "Closing must return paid output");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void flightAndImpact(TestContext context) {
        World world = context.getWorld();
        for (Item weapon : new Item[]{Items.BOW, Items.CROSSBOW}) {
            float speed = weapon == Items.BOW ? 3.0f : 3.15f;
            for (ArrowParts parts : ArrowParts.values()) {
                context.assertTrue(((RangedWeaponItem) weapon).getProjectiles().test(new ItemStack(parts.item)),
                    "Weapon must accept " + parts.item);
                var shot = new TestShot(world, parts.item, weapon);
                var vanilla = new TestShot(world, Items.ARROW, weapon);
                Vec3d expected = vanilla.sample(speed, parts.feathered ? 1 : 2);
                if (!parts.feathered) expected = expected.multiply(0.75);
                context.assertTrue(expected.squaredDistanceTo(shot.sample(speed, 1)) < 0.000000001,
                    "Wrong speed or spread for " + parts.item);
                for (boolean crit : new boolean[]{false, true}) {
                    float baseline = vanilla.hit(world, speed, crit);
                    float damage = shot.hit(world, speed, crit);
                    context.assertEquals(damage, parts.tipped ? baseline : baseline * 0.5f,
                        "Wrong damage for " + parts.item + " with " + weapon);
                }
            }
        }
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void projectileAppearanceSurvivesReload(TestContext context) {
        for (ArrowParts part : ArrowParts.values()) {
            ArrowEntity arrow = new TestShot(context.getWorld(), part.item, Items.BOW);
            ArrowParts expected = part == ArrowParts.COMPLETE ? null : part;
            context.assertTrue(((ArrowAppearance) arrow).meow$visibleArrow() == expected, "New arrow " + part);
            var saved = arrow.writeNbt(new NbtCompound());
            var restored = new ArrowEntity(EntityType.ARROW, context.getWorld());
            restored.readNbt(saved);
            context.assertTrue(((ArrowAppearance) restored).meow$visibleArrow() == expected, "Restored arrow " + part);
        }
        context.complete();
    }

    private static final class TestShot extends ArrowEntity {
        TestShot(World world, Item arrow, Item weapon) {
            super(world, 0, 64, 0, new ItemStack(arrow), new ItemStack(weapon));
        }

        Vec3d sample(float speed, float spread) {
            random.setSeed(42);
            setVelocity(1, 0, 0, speed, spread);
            return getVelocity();
        }

        float hit(World world, float speed, boolean critical) {
            sample(speed, 0);
            setCritical(critical);
            LivingEntity target = new CowEntity(EntityType.COW, world);
            target.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(100);
            target.setHealth(100);
            float health = target.getHealth();
            onEntityHit(new EntityHitResult(target));
            return health - target.getHealth();
        }
    }
}
