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
        shoot(level, enchanted.copy(), origin).tick();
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
