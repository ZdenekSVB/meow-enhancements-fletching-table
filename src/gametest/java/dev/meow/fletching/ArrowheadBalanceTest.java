package dev.meow.fletching;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class ArrowheadBalanceTest {
    @GameTest
    public void blockedPiercingArrows(GameTestHelper test) {
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(test.absolutePos(new BlockPos(1, 2, 1))));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
        var shield = new ItemStack(Items.SHIELD);
        shield.set(net.minecraft.core.component.DataComponents.UNBREAKABLE, net.minecraft.util.Unit.INSTANCE);
        player.setItemInHand(InteractionHand.OFF_HAND, shield);
        player.startUsingItem(InteractionHand.OFF_HAND);
        for (int tick = 0; tick < 6; tick++) player.tick();
        player.setYHeadRot(0);
        test.assertTrue(player.getItemBlockingWith() != null, "Shield is raised and ready");
        test.assertTrue(player.getArmorValue() > 0, "Puncture is tested against armor");

        // The first nextBoolean() succeeds with seed 0 and fails with seed 4096.
        for (var parts : ArrowParts.values()) {
            if (parts.shape != HeadShape.PIERCING) continue;
            test.assertValueEqual(hitPlayer(test, player, parts.item, 0, 1), 1f, parts + " punctures for half a heart");
            test.assertValueEqual(hitPlayer(test, player, parts.item, 4096, 1), 0f, parts + " can be fully blocked");
        }
        test.assertValueEqual(hitPlayer(test, player, Items.ARROW, 0, 1), 0f, "Basic arrow is blocked");
        test.assertValueEqual(hitPlayer(test, player, MeowFletching.BARBED, 0, 1), 0f, "Barbed arrow is blocked");
        float rear = hitPlayer(test, player, MeowFletching.PIERCING, 0, -1);
        player.stopUsingItem();
        test.assertTrue(rear > 1f, "A hit from behind deals regular piercing damage");
        test.assertValueEqual(hitPlayer(test, player, MeowFletching.PIERCING, 4096, 1), rear,
            "A lowered shield also takes regular damage");
        test.succeed();
    }

    private static float hitPlayer(GameTestHelper test, Player player, Item ammo, long seed, int side) {
        player.setHealth(player.getMaxHealth());
        player.damageCooldownTime = 0;
        var arrow = new Arrow(test.getLevel(), player.getX(), player.getEyeY(), player.getZ() + side,
            new ItemStack(ammo), null) {
            void hit() { onHitEntity(new EntityHitResult(player)); }
        };
        arrow.setDeltaMovement(0, 0, -2 * side);
        arrow.getRandom().setSeed(seed);
        arrow.hit();
        arrow.discard();
        return player.getMaxHealth() - player.getHealth();
    }

    @GameTest
    public void dispenserAgainstZombies(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(1, 41, 1));
        var state = Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.DOWN);
        level.setBlockAndUpdate(pos, state);
        var source = new BlockSource(level, pos, state, (DispenserBlockEntity) level.getBlockEntity(pos));
        for (boolean armored : new boolean[]{false, true}) {
            checkHits(test, source, Items.ARROW, armored, armored ? 26 : 6);
            checkHits(test, source, MeowFletching.PIERCING, armored, armored ? 13 : 10);
            checkHits(test, source, MeowFletching.BARBED, armored, armored ? 32 : 3);
        }
        level.removeBlock(pos, false);
        test.succeed();
    }

    private static void checkHits(GameTestHelper test, BlockSource source, Item ammo, boolean armored, int expected) {
        var level = test.getLevel();
        var zombie = new Zombie(level);
        zombie.setNoAi(true);
        zombie.setNoGravity(true);
        // This drop gives a landed standard arrow 4 incoming damage, reproducing the 6 / 26 baseline.
        zombie.setPos(Vec3.atBottomCenterOf(source.pos().below(26)));
        if (armored) {
            zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
            zombie.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
            zombie.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
            zombie.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
        }
        level.addFreshEntity(zombie);
        zombie.tick();
        test.assertValueEqual(zombie.getArmorValue(), armored ? 22 : 2, "Zombie armor including natural protection");
        var muzzle = new AABB(source.pos()).inflate(1);
        // MC 26.4: an item says how a dispenser fires it through its dispense_behavior component.
        var behavior = new ItemStack(ammo).get(net.minecraft.core.component.DataComponents.DISPENSE_BEHAVIOR);
        test.assertTrue(behavior != null, ammo + " has a dispenser behaviour");
        int hits = 0;
        for (int attempts = 0; attempts < 1500 && zombie.isAlive(); attempts++) {
            zombie.damageCooldownTime = 0; // Count distinct hits outside the ordinary damage cooldown.
            float health = zombie.getHealth();
            net.minecraft.core.dispenser.DispenseBehavior.dispense(behavior.value(), source, new ItemStack(ammo));
            var arrow = level.getEntitiesOfClass(Arrow.class, muzzle).getFirst();
            for (int tick = 0; tick < 32 && !arrow.isRemoved() && arrow.getY() > zombie.getY(); tick++)
                arrow.tick();
            if (zombie.getHealth() < health) hits++;
            arrow.discard();
        }
        test.assertFalse(zombie.isAlive(), "Dispenser must kill the zombie");
        test.assertValueEqual(hits, expected, ammo + ", armored=" + armored);
        zombie.discard();
    }
}
