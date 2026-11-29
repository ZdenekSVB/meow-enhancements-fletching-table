package dev.meow.fletching;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class BreezeArrowTest {
    @GameTest
    public void burstOnBlocksAndMobs(GameTestHelper test) {
        var level = test.getLevel();
        var origin = Vec3.atCenterOf(test.absolutePos(new BlockPos(1, 15, 1)));
        var ammo = new ItemStack(ArrowParts.BREEZE_COMPLETE.item);
        var wall = BlockPos.containing(origin.add(3, 0, 0));
        level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        var nearby = cow(level, origin.add(2, -0.6, 1));
        var plain = shoot(level, ammo, origin);
        plain.tick();
        test.assertTrue(nearby.getDeltaMovement().lengthSqr() > 0.001, "Base arrow makes a wind burst on a block");
        test.assertTrue(level.getBlockState(wall).is(Blocks.STONE), "Wind leaves the stone wall intact");
        nearby.setDeltaMovement(Vec3.ZERO);
        plain.tick();
        test.assertTrue(nearby.getDeltaMovement().lengthSqr() == 0, "An embedded arrow does not gust again");
        plain.discard();
        level.removeBlock(wall, false);
        var target = cow(level, origin.add(3, -0.6, 0));
        float health = nearby.getHealth();
        shoot(level, ammo, origin).tick();
        test.assertTrue(target.getHealth() < target.getMaxHealth(), "The arrow deals its direct hit");
        test.assertTrue(nearby.getDeltaMovement().lengthSqr() > 0.001 && nearby.getHealth() == health,
            "Impact on a mob pushes a bystander without adding area damage");
        nearby.discard();
        target.discard();
        test.succeed();
    }

    @GameTest
    public void crosswindFlightAndRecovery(GameTestHelper test) {
        var level = test.getLevel();
        var origin = Vec3.atCenterOf(test.absolutePos(new BlockPos(1, 24, 1)));
        var plain = new ItemStack(ArrowParts.BREEZE_PIERCING.item);
        var enchanted = ShaftUpgrade.CROSSWIND.upgrade(plain).result();
        var hit = cow(level, origin.add(3, -0.6, 0));
        for (int seed = 0; seed < 40 && !hit.hasAttached(EmbeddedArrows.MARKS); seed++) {
            hit.setHealth(hit.getMaxHealth());
            hit.damageCooldownTime = 0;
            var first = shoot(level, enchanted.copy(), origin);
            first.getRandom().setSeed(seed);
            first.tick();
        }
        hit.kill(level);
        var recovered = level.getEntitiesOfClass(ItemEntity.class, hit.getBoundingBox().inflate(4),
            drop -> ItemStack.matches(drop.getItem(), enchanted));
        test.assertTrue(recovered.size() == 1 && recovered.getFirst().getItem().hasFoil(), "One attuned arrow survives the hit");
        var nextShot = recovered.getFirst().getItem().copy();
        recovered.getFirst().discard();
        hit.discard();

        var left = cow(level, origin.add(2, -0.6, -1.1));
        var right = cow(level, origin.add(3, -0.6, 1.2));
        var behindWall = cow(level, origin.add(1, -0.6, 1.85));
        var wall = BlockPos.containing(origin.add(1, 0, 1));
        level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        var basic = shoot(level, plain, origin);
        basic.tick();
        test.assertTrue(left.getDeltaMovement().lengthSqr() == 0 && right.getDeltaMovement().lengthSqr() == 0,
            "Unmodified shafts have no flight effect");
        basic.discard();
        var arrow = shoot(level, nextShot, origin);
        arrow.tick();
        test.assertTrue(!arrow.isRemoved() && left.getDeltaMovement().z < 0 && right.getDeltaMovement().z > 0,
            "A recovered upgraded arrow pushes to both sides before impact");
        test.assertTrue(behindWall.getDeltaMovement().lengthSqr() == 0, "Crosswind cannot pass through a solid wall");
        test.assertTrue(left.getHealth() == left.getMaxHealth() && right.getHealth() == right.getMaxHealth(), "The wake deals no damage");
        arrow.discard();
        left.discard();
        right.discard();
        behindWall.discard();
        level.removeBlock(wall, false);
        test.succeed();
    }

    @GameTest
    public void crosswindFollowsTheArrowEveryTick(GameTestHelper test) {
        var level = test.getLevel();
        var origin = Vec3.atCenterOf(test.absolutePos(new BlockPos(1, 33, 1)));
        var ammo = ShaftUpgrade.CROSSWIND.upgrade(new ItemStack(ArrowParts.BREEZE_COMPLETE.item)).result();
        var arrow = shoot(level, ammo, origin);
        arrow.setDeltaMovement(0.25, 0, 0);
        var target = cow(level, origin.add(0.6, -0.6, 1.1));
        // Keep the mob inside the wake long enough to receive two consecutive pushes.
        target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.7);
        target.setNoAi(false);
        for (int tick = 0; tick < 2; tick++) {
            double before = target.getDeltaMovement().z;
            double z = target.getZ();
            arrow.tick();
            test.assertTrue(target.getDeltaMovement().z > before, "Nearby mob is pushed away on flight tick " + tick);
            target.tick();
            test.assertTrue(target.getZ() > z, "The mob moves outward on flight tick " + tick);
        }
        target.setPos(origin.add(0, 0, 5));
        target.setDeltaMovement(Vec3.ZERO);
        arrow.tick();
        test.assertTrue(target.getDeltaMovement().equals(Vec3.ZERO), "No further push outside the moving wind");
        arrow.discard();
        target.discard();
        test.succeed();
    }

    @GameTest
    public void crosswindLeavesTheShotLaneClear(GameTestHelper test) {
        var level = test.getLevel();
        var origin = Vec3.atCenterOf(test.absolutePos(new BlockPos(1, 61, 1)));
        var flight = new Vec3(0.8, 0, 0.6);
        var left = new Vec3(-flight.z, 0, flight.x);
        var target = cow(level, origin.add(flight.scale(3)).add(left.scale(0.15)).add(0, -0.65, 0));
        var beside = cow(level, origin.add(flight.scale(1.3)).add(left.scale(1.3)).add(0, -0.65, 0));
        var behindTarget = cow(level, origin.add(flight.scale(5)).add(0, -0.65, 0));
        var ammo = ShaftUpgrade.CROSSWIND.upgrade(new ItemStack(ArrowParts.BREEZE_COMPLETE.item)).result();
        var arrow = shoot(level, ammo, origin);
        arrow.setDeltaMovement(flight.scale(1.1));
        float health = target.getHealth();
        for (int tick = 0; tick < 6 && target.getHealth() == health; tick++) {
            arrow.tick();
            if (target.getHealth() == health) {
                test.assertTrue(target.getDeltaMovement().lengthSqr() == 0, "The wake leaves the intended target in place before impact");
            }
        }
        test.assertTrue(target.getHealth() < health, "The arrow hits the intended mob");
        var wind = beside.getDeltaMovement();
        test.assertTrue(wind.dot(left) > 0 && Math.abs(wind.dot(flight)) < 1e-5 && wind.y == 0,
            "A diagonal shot sends the bystander sideways without a forward or vertical impulse");
        test.assertTrue(behindTarget.getDeltaMovement().lengthSqr() == 0, "The burst leaves the next mob in the firing lane alone");
        test.assertTrue(target.getDeltaMovement().horizontalDistance() < 0.6, "The intended target receives no extra wind knockback");
        target.discard();
        beside.discard();
        behindTarget.discard();
        arrow.discard();
        test.succeed();
    }

    @GameTest
    public void crosswindHalvesDrop(GameTestHelper test) {
        var level = test.getLevel();
        var origin = Vec3.atCenterOf(test.absolutePos(new BlockPos(1, 42, 1)));
        for (var parts : new ArrowParts[]{ArrowParts.BREEZE_WOOD, ArrowParts.BREEZE_COMPLETE}) {
            var ammo = new ItemStack(parts.item);
            var plain = shoot(level, ammo, origin);
            var upgraded = shoot(level, ShaftUpgrade.CROSSWIND.upgrade(ammo).result(), origin.add(0, 0, 6));
            plain.setNoGravity(false);
            upgraded.setNoGravity(false);
            plain.setDeltaMovement(0.8, 0, 0);
            upgraded.setDeltaMovement(0.8, 0, 0);
            for (int tick = 0; tick < 12; tick++) {
                plain.tick();
                upgraded.tick();
            }
            double plainDrop = origin.y - plain.getY();
            double upgradedDrop = origin.y - upgraded.getY();
            com.mojang.logging.LogUtils.getLogger().info("Breeze arrow drop [{}] after 12 ticks: basic {}, crosswind {}", parts, plainDrop, upgradedDrop);
            test.assertTrue(plainDrop > 1 && Math.abs(upgradedDrop - plainDrop * 0.5) < 0.00001,
                "Actual drop after 12 ticks: " + plainDrop + " basic, " + upgradedDrop + " upgraded");
            test.assertTrue(Math.abs(plain.getX() - upgraded.getX()) < 0.00001, "Horizontal travel stays the same");
            plain.discard();
            upgraded.discard();
        }
        test.succeed();
    }

    @GameTest
    public void breezePushDistanceOnStone(GameTestHelper test) {
        var level = test.getLevel();
        var ground = test.absolutePos(new BlockPos(1, 54, 1));
        for (int x = 0; x <= 5; x++) {
            for (int z = -1; z <= 14; z++) level.setBlockAndUpdate(ground.offset(x, 0, z), Blocks.STONE.defaultBlockState());
        }
        var start = Vec3.atBottomCenterOf(ground.above());
        for (boolean impact : new boolean[]{true, false}) {
            var wall = ground.above().east(3);
            if (impact) level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
            var target = cow(level, start.add(2.25, 0, 1.25));
            target.setNoGravity(false);
            target.setNoAi(false);
            target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);
            target.setOnGround(true);
            var ammo = new ItemStack(ArrowParts.BREEZE_COMPLETE.item);
            if (!impact) ammo = ShaftUpgrade.CROSSWIND.upgrade(ammo).result();
            var before = target.position();
            var arrow = shoot(level, ammo, start.add(0, target.getBbHeight() * .5, 0));
            arrow.tick();
            arrow.discard();
            for (int tick = 0; tick < 40; tick++) target.tick();
            double distance = target.position().subtract(before).horizontalDistance();
            com.mojang.logging.LogUtils.getLogger().info("Breeze horizontal displacement on stone at 1.25 blocks, {}: {}", impact ? "impact" : "single crosswind pass", distance);
            // Previous tuning moved the same target 3.42 blocks on impact or 0.74 in a single pass.
            if (impact) test.assertTrue(distance >= 2, "A nearby mob is knocked sideways by the burst");
            else test.assertTrue(distance >= 2.0 && distance <= 3.0, "One crosswind pass moves the mob two to three blocks");
            target.discard();
            if (impact) level.removeBlock(wall, false);
        }
        test.succeed();
    }

    private static Cow cow(ServerLevel level, Vec3 feet) {
        var cow = new Cow(EntityTypes.COW, level);
        cow.setPos(feet);
        cow.setNoAi(true);
        cow.setNoGravity(true);
        level.addFreshEntity(cow);
        return cow;
    }

    private static Arrow shoot(ServerLevel level, ItemStack ammo, Vec3 from) {
        var arrow = new Arrow(level, from.x, from.y, from.z, ammo, new ItemStack(Items.BOW));
        arrow.pickup = Arrow.Pickup.ALLOWED;
        arrow.setNoGravity(true);
        arrow.setDeltaMovement(5, 0, 0);
        level.addFreshEntity(arrow);
        return arrow;
    }
}
