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
