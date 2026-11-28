package dev.meow.fletching;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class CopperArrowTest {
    @GameTest
    public void lightningAtImpact(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(1, 35, 1));
        var biomes = level.registryAccess().lookupOrThrow(Registries.BIOME);
        var from = pos.offset(-7, -7, -7);
        var to = pos.offset(7, 7, 7);
        var originalBiome = level.getBiome(pos);
        float rain = level.getRainLevel(1);
        level.setRainLevel(1);
        float thunder = level.getThunderLevel(1);
        var seeds = RandomSource.create(87311052L);
        var target = new Cow(EntityTypes.COW, level);
        target.setPos(Vec3.atBottomCenterOf(pos));
        target.setNoAi(true);
        level.addFreshEntity(target);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        var copper = new ItemStack(ArrowParts.COPPER_COMPLETE.item);
        try {
            FillBiomeCommand.fill(level, from, to, biomes.getOrThrow(Biomes.PLAINS));
            level.setThunderLevel(0);
            level.setRainLevel(0);
            measureStrikes(test, pos, target, copper, seeds, "clear", 5);
            level.setRainLevel(1);
            measureStrikes(test, pos, target, copper, seeds, "rain", 35);
            level.setThunderLevel(1);
            measureStrikes(test, pos, target, copper, seeds, "thunder", 50);
            measureStrikes(test, pos, target, new ItemStack(Items.ARROW), seeds, "ordinary arrow in thunder", 0);
            level.setBlockAndUpdate(pos.above(4), Blocks.GLASS.defaultBlockState());
            measureStrikes(test, pos, target, copper, seeds, "thunder under glass", 0);
            level.removeBlock(pos.above(4), false);
            FillBiomeCommand.fill(level, from, to, biomes.getOrThrow(Biomes.SNOWY_PLAINS));
            test.assertValueEqual(CopperArrows.strikeChance(level, pos), 50, "Thunder takes precedence in snow");
            level.setThunderLevel(0);
            measureStrikes(test, pos, target, copper, seeds, "snow", 15);
            FillBiomeCommand.fill(level, from, to, biomes.getOrThrow(Biomes.DESERT));
            measureStrikes(test, pos, target, copper, seeds, "dry biome during rain", 5);
            target.discard();
            FillBiomeCommand.fill(level, from, to, biomes.getOrThrow(Biomes.PLAINS));
            level.setThunderLevel(1);
            measureStrikes(test, pos, null, copper, seeds, "block in thunder", 0);
            var minecart = new Minecart(EntityTypes.MINECART, level);
            minecart.setPos(Vec3.atBottomCenterOf(pos));
            level.addFreshEntity(minecart);
            try {
                measureStrikes(test, pos, minecart, copper, seeds, "minecart in thunder", 50);
            } finally {
                minecart.discard();
            }

            var shot = new TestShot(level, Vec3.atCenterOf(pos), copper);
            long seed = seeds.nextLong();
            shot.getRandom().setSeed(seed);
            CopperArrows.onImpact(level, shot, new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, pos.below(), false));
            test.assertValueEqual(shot.getRandom().nextInt(), RandomSource.create(seed).nextInt(), "Block impact skips the lightning roll entirely");
            shot.discard();
        } finally {
            target.discard();
            level.removeBlock(pos.above(4), false);
            level.removeBlock(pos.below(), false);
            level.setThunderLevel(thunder);
            level.setRainLevel(rain);
            FillBiomeCommand.fill(level, from, to, originalBiome);
        }
        test.succeed();
    }

    private static void measureStrikes(GameTestHelper test, BlockPos pos, Entity target, ItemStack ammo, RandomSource seeds,
                                       String weather, int expectedPercent) {
        var level = test.getLevel();
        int samples = 1000;
        int strikes = 0;
        var start = Vec3.atBottomCenterOf(pos).add(0, 3, 0);
        var bounds = new AABB(pos).inflate(3);
        for (int i = 0; i < samples; i++) {
            if (target instanceof Cow cow) {
                cow.setHealth(cow.getMaxHealth());
                cow.setInvulnerableTime(0);
            }
            if (target instanceof Minecart minecart) minecart.setDamage(0);
            var shot = new TestShot(level, start, ammo);
            shot.getRandom().setSeed(seeds.nextLong());
            shot.setBaseDamage(0.25);
            shot.setDeltaMovement(0, -4, 0);
            level.addFreshEntity(shot);
            shot.tick();
            test.assertTrue(target == null ? shot.collision instanceof BlockHitResult block && block.getBlockPos().equals(pos.below())
                    : shot.collision instanceof EntityHitResult hit && hit.getEntity() == target,
                "Shot " + i + " must actually hit its target in " + weather);
            var bolts = level.getEntitiesOfClass(LightningBolt.class, bounds, bolt -> !bolt.isRemoved());
            test.assertTrue(bolts.size() <= 1, "At most one bolt per hit");
            strikes += bolts.size();
            bolts.forEach(LightningBolt::discard);
            shot.discard();
        }
        com.mojang.logging.LogUtils.getLogger().info("Copper arrow impacts [{}]: {} lightning bolts / {} hits", weather, strikes, samples);
        double p = expectedPercent / 100.0;
        test.assertTrue(Math.abs(strikes - samples * p) <= 5 * Math.sqrt(samples * p * (1 - p)),
            weather + ": " + strikes + "/" + samples + " bolts, expected " + expectedPercent + "%");
    }

    @GameTest
    public void pulseBlueprintRecipe(GameTestHelper test) {
        var level = test.getLevel();
        var grid = blueprintGrid(Items.ARROW.getDefaultInstance());
        var recipes = level.getServer().getRecipeManager();
        var recipe = recipes.getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow().value();
        var blueprint = recipe.assemble(grid);
        test.assertTrue(blueprint.is(MeowFletching.PULSE_PATTERN) && blueprint.getCount() == 1, "The 3x3 layout crafts one pulse blueprint");
        for (var parts : ArrowParts.values()) {
            var candidate = blueprintGrid(parts.item.getDefaultInstance());
            test.assertTrue(recipe.matches(candidate, level) == (parts.tipped && parts.feathered),
                "Only arrows with a shaft, head and fletching qualify: " + parts);
        }
        var upgraded = ShaftUpgrade.REDSTONE_PULSE.upgrade(ArrowParts.COPPER_BARBED.item.getDefaultInstance()).result();
        for (var arrow : List.of(Items.TIPPED_ARROW.getDefaultInstance(), Items.SPECTRAL_ARROW.getDefaultInstance(), upgraded))
            test.assertTrue(recipe.matches(blueprintGrid(arrow), level), "Complete special arrow qualifies: " + arrow);
        for (var part : List.of(Items.STICK, MeowFletching.FLINT_POINT, MeowFletching.FLETCHING))
            test.assertFalse(recipe.matches(blueprintGrid(part.getDefaultInstance()), level), "Separate pieces cannot replace the arrow");
        test.assertFalse(recipe.matches(blueprintGrid(ItemStack.EMPTY), level), "A complete arrow is required");

        var torch = Items.REDSTONE_TORCH.getDefaultInstance();
        var paper = Items.PAPER.getDefaultInstance();
        var copper = Items.COPPER_INGOT.getDefaultInstance();
        var block = Items.REDSTONE_BLOCK.getDefaultInstance();
        var swapped = CraftingInput.of(3, 3, List.of(torch, Items.ARROW.getDefaultInstance(), torch, copper, paper, copper, block, block, block));
        test.assertFalse(recipe.matches(swapped, level), "The arrow must be in the middle");
        var previous = CraftingInput.of(3, 3, List.of(torch, paper, torch, copper, block, copper, torch, paper, torch));
        test.assertFalse(recipe.matches(previous, level), "The four-torch recipe is no longer valid");
        var oldGrid = CraftingInput.of(2, 2, List.of(copper, ItemStack.EMPTY, new ItemStack(Items.REDSTONE), paper));
        test.assertFalse(recipes.getRecipeFor(RecipeType.CRAFTING, oldGrid, level).isPresent(), "The old 2x2 recipe has been removed");
        test.succeed();
    }

    private static CraftingInput blueprintGrid(ItemStack arrow) {
        var torch = Items.REDSTONE_TORCH.getDefaultInstance();
        var copper = Items.COPPER_INGOT.getDefaultInstance();
        var block = Items.REDSTONE_BLOCK.getDefaultInstance();
        return CraftingInput.of(3, 3, List.of(torch, Items.PAPER.getDefaultInstance(), torch, copper, arrow, copper, block, block, block));
    }

    @GameTest(maxTicks = 45)
    public void redstonePulseOnImpact(GameTestHelper test) {
        var level = test.getLevel();
        var target = test.absolutePos(new BlockPos(1, 28, 1));
        var lamp = target.east();
        level.setBlockAndUpdate(target, Blocks.REDSTONE_LAMP.defaultBlockState());
        level.setBlockAndUpdate(lamp, Blocks.REDSTONE_LAMP.defaultBlockState());
        level.setBlockAndUpdate(target.above(2), Blocks.STONE.defaultBlockState());
        var contact = Vec3.atBottomCenterOf(target.above());
        var hit = new BlockHitResult(contact, Direction.UP, target, false);
        var plain = new ItemStack(ArrowParts.COPPER_COMPLETE.item);
        new TestShot(level, contact, plain).impact(hit);
        test.assertFalse(level.getBlockState(lamp).getValue(RedstoneLampBlock.LIT), "No pulse from the basic arrow");
        var upgraded = ShaftUpgrade.REDSTONE_PULSE.upgrade(plain).result();
        var shot = new TestShot(level, contact, upgraded);
        shot.impact(hit);
        test.assertTrue(level.getBlockState(target).getValue(RedstoneLampBlock.LIT)
            && level.getBlockState(lamp).getValue(RedstoneLampBlock.LIT), "Direct and adjacent lamps light indoors");
        test.assertValueEqual(level.getSignal(target, Direction.EAST), 15, "Maximum signal");
        test.assertTrue(ShaftUpgrade.REDSTONE_PULSE.active(shot.getPickupItemStackOrigin()), "Embedded arrow keeps the upgrade");
        test.runAfterDelay(10, () -> new TestShot(level, contact, upgraded).impact(hit));
        test.runAfterDelay(25, () -> test.assertValueEqual(level.getSignal(target, Direction.EAST), 15, "Second shot extends the pulse"));
        test.runAfterDelay(37, () -> {
            test.assertValueEqual(level.getSignal(target, Direction.EAST), 0, "Power expires");
            test.assertFalse(level.getBlockState(lamp).getValue(RedstoneLampBlock.LIT)
                || level.getBlockState(target).getValue(RedstoneLampBlock.LIT), "Both lamps turn off");
            level.removeBlock(target.above(2), false);
            level.removeBlock(target, false);
            level.removeBlock(lamp, false);
            test.succeed();
        });
    }

    private static final class TestShot extends Arrow {
        HitResult collision;

        TestShot(ServerLevel level, Vec3 from, ItemStack ammo) {
            super(level, from.x, from.y, from.z, ammo.copy(), new ItemStack(Items.BOW));
            setDeltaMovement(0, -1, 0);
        }

        @Override protected void onHit(HitResult hit) {
            collision = hit;
            super.onHit(hit);
        }
        void impact(HitResult hit) { onHit(hit); }
    }
}
