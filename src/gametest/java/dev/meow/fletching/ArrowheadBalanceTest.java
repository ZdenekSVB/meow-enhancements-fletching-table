package dev.meow.fletching;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ArrowheadBalanceTest {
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
        var behavior = DispenserBlock.DISPENSER_REGISTRY.get(ammo);
        int hits = 0;
        for (int attempts = 0; attempts < 1500 && zombie.isAlive(); attempts++) {
            zombie.damageCooldownTime = 0; // Count distinct hits outside the ordinary damage cooldown.
            float health = zombie.getHealth();
            behavior.dispense(source, new ItemStack(ammo));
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
