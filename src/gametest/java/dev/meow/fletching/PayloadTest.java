package dev.meow.fletching;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.advancements.predicates.BlockPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.AdventureModePredicate;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BannerPatterns;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.vault.VaultState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class PayloadTest {
    @GameTest
    public void materialAssembly(GameTestHelper test) {
        for (var raw : new Item[]{Items.STICK, Items.BONE, Items.BAMBOO}) {
            for (var material : HeadMaterial.values()) {
                for (var shape : HeadShape.values()) {
                    var batch = FletchingBatch.match(new ItemStack(raw), new ItemStack(material.raw), new ItemStack(Items.FEATHER), shape);
                    var product = ArrowParts.appearance(batch.result().getItem());
                    test.assertTrue(batch.count() == 6 && product.body == ArrowParts.Body.fromRaw(raw)
                        && product.material == material && product.shape == shape && product.feathered, "Six complete arrows");
                    var points = FletchingBatch.match(ItemStack.EMPTY, new ItemStack(material.raw), ItemStack.EMPTY, shape);
                    var shafts = FletchingBatch.match(new ItemStack(raw), ItemStack.EMPTY, ItemStack.EMPTY, shape);
                    var finished = FletchingBatch.match(shafts.result(), points.result(), new ItemStack(Items.FEATHER), shape);
                    test.assertTrue(finished.count() == 4 && finished.result().is(product.item), "Four arrows from parts");
                }
            }
        }
        test.succeed();
    }

    @GameTest
    public void crossbowLoadsHeldItem(GameTestHelper test) {
        var player = (ServerPlayer) test.makeMockServerPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(test.absolutePos(new BlockPos(1, 3, 1))));
        var bow = new ItemStack(Items.CROSSBOW);
        player.getInventory().setItem(5, new ItemStack(Items.ARROW, 16));
        for (var hand : InteractionHand.values()) {
            var other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            var torches = new ItemStack(Items.TORCH, 3);
            player.setItemInHand(hand, bow);
            player.setItemInHand(other, torches);
            test.assertTrue(player.getProjectile(bow) == torches, "Opposite hand has priority");
            var weapon = (CrossbowItem) bow.getItem();
            weapon.use(test.getLevel(), player, hand);
            weapon.onUseTick(test.getLevel(), player, bow, bow.getUseDuration(player) - CrossbowItem.getChargeDuration(bow, player) - 1);
            var charge = bow.get(DataComponents.CHARGED_PROJECTILES);
            test.assertTrue(charge.contains(Items.TORCH) && torches.getCount() == 2 && charge.items().size() == 1, "One paid item");
            weapon.performShooting(test.getLevel(), player, hand, bow, 3.15f, 0f, null);
            var shots = test.getLevel().getEntitiesOfClass(CrossbowPayload.class, player.getBoundingBox().inflate(2));
            test.assertValueEqual(shots.size(), 1, "Crossbow spawned an item projectile");
            shots.getFirst().discard();
        }
        test.succeed();
    }

    @GameTest
    public void crossbowAdvancementUnlocks(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var bow = new ItemStack(Items.CROSSBOW);
        var weapon = (CrossbowItem) bow.getItem();
        var hand = InteractionHand.MAIN_HAND;
        var pick = new ItemStack(BuiltInRegistries.ITEM.getValue(PayloadFixtures.PICK));
        var dye = new ItemStack(Items.DYE.blue(), 2);
        player.setItemInHand(hand, bow);
        player.setItemInHand(InteractionHand.OFF_HAND, pick);
        test.assertTrue(player.getProjectile(bow).isEmpty(), "A new player cannot load tools");
        player.setItemInHand(InteractionHand.OFF_HAND, dye);
        test.assertTrue(player.getProjectile(bow).isEmpty(), "A new player cannot load dyes");
        weapon.use(level, player, hand);
        test.assertTrue(!player.isUsingItem() && dye.getCount() == 2, "Locked ammunition stays in hand");
        player.getInventory().setItem(5, new ItemStack(Items.ARROW, 8));
        test.assertTrue(player.getProjectile(bow).is(Items.ARROW), "Ordinary arrows remain available");

        setProgress(player, "whos_the_pillager_now", true);
        player.setItemInHand(InteractionHand.OFF_HAND, pick);
        test.assertTrue(player.getProjectile(bow).is(Items.ARROW), "The pillager unlock does not grant tools");
        player.setItemInHand(InteractionHand.OFF_HAND, dye);
        weapon.use(level, player, hand);
        weapon.onUseTick(level, player, bow, bow.getUseDuration(player) - CrossbowItem.getChargeDuration(bow, player) - 1);
        var charge = bow.get(DataComponents.CHARGED_PROJECTILES);
        test.assertTrue(charge.contains(Items.DYE.blue()) && dye.getCount() == 1, "Unlocked dye is paid at load");
        setProgress(player, "whos_the_pillager_now", false);
        setProgress(player, "two_birds_one_arrow", true);
        test.assertTrue(player.getProjectile(bow).is(Items.ARROW), "The tool unlock does not grant dyes");
        player.setItemInHand(InteractionHand.OFF_HAND, pick);
        test.assertTrue(player.getProjectile(bow) == pick, "The tool unlock covers modded tools");
        weapon.use(level, player, hand);
        test.assertTrue(charge.equals(bow.get(DataComponents.CHARGED_PROJECTILES)) && bow.getDamageValue() == 0,
            "A player without the dye unlock cannot fire or lose a preloaded dye");
        setProgress(player, "whos_the_pillager_now", true);
        weapon.use(level, player, hand);
        test.assertFalse(CrossbowItem.isCharged(bow), "The same charge fires once the shooter qualifies");
        test.succeed();
    }

    static void setProgress(ServerPlayer player, String name, boolean completed) {
        var advancement = player.level().getServer().getAdvancements().get(Identifier.withDefaultNamespace("adventure/" + name));
        for (var criterion : advancement.value().criteria().keySet()) {
            if (completed) player.getAdvancements().award(advancement, criterion);
            else player.getAdvancements().revoke(advancement, criterion);
        }
    }

    @GameTest
    public void physicalAxeSurvival(GameTestHelper test) {
        physicalAxe(test, GameType.SURVIVAL, InteractionHand.OFF_HAND);
    }

    @GameTest
    public void physicalAxeCreative(GameTestHelper test) {
        physicalAxe(test, GameType.CREATIVE, InteractionHand.MAIN_HAND);
    }

    private static void physicalAxe(GameTestHelper test, GameType mode, InteractionHand bowHand) {
        var level = test.getLevel();
        var player = (ServerPlayer) test.makeMockServerPlayer(mode);
        setProgress(player, "two_birds_one_arrow", true);
        var origin = test.absolutePos(new BlockPos(1, 4, 1));
        var target = origin.south(4);
        player.setPos(origin.getX() + .5, origin.getY() - 1.1, origin.getZ() + .5);
        player.setXRot(0);
        player.setYRot(0);
        level.setBlockAndUpdate(target, Blocks.OAK_LOG.defaultBlockState());
        var toolHand = bowHand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        var bow = new ItemStack(Items.CROSSBOW);
        var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        bow.enchant(enchantments.getOrThrow(Enchantments.MULTISHOT), 1);
        var axe = new ItemStack(Items.IRON_AXE);
        axe.setDamageValue(17);
        axe.set(DataComponents.CUSTOM_NAME, Component.literal("Test axe"));
        axe.enchant(enchantments.getOrThrow(Enchantments.EFFICIENCY), 2);
        var expected = axe.copy();
        player.setItemInHand(bowHand, bow);
        player.setItemInHand(toolHand, axe);
        chargeHeldCrossbow(player, bowHand, bow);
        var charged = bow.get(DataComponents.CHARGED_PROJECTILES).items();
        test.assertTrue(player.getItemInHand(toolHand).isEmpty() && charged.size() == 1
            && ItemStack.matches(charged.getFirst().create(), expected), "The charge owns the exact tool");
        player.setItemInHand(toolHand, new ItemStack(Items.APPLE));
        fireHeldTool(test, player, bowHand, bow);
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(target).inflate(1));
        expected.setDamageValue(18);
        test.assertTrue(level.getBlockState(target).isAir() && drops.stream().anyMatch(e -> e.getItem().is(Items.OAK_LOG)),
            "The flying axe harvests the hit log and drops its loot");
        test.assertTrue(drops.stream().filter(e -> e.getItem().is(Items.IRON_AXE)).count() == 1
            && drops.stream().anyMatch(e -> ItemStack.matches(e.getItem(), expected)), "One named enchanted axe, one use of wear");
        test.assertTrue(player.getItemInHand(bowHand) == bow && player.getItemInHand(toolHand).is(Items.APPLE),
            "The impact preserves both current hands");
        test.assertTrue(player.hasInfiniteMaterials() == (mode == GameType.CREATIVE), "Game mode restored after impact");
        test.succeed();
    }

    @GameTest
    public void crossbowPickUsesPlayerMiningLoot(GameTestHelper test) {
        var level = test.getLevel();
        var player = (ServerPlayer) test.makeMockServerPlayer(GameType.SURVIVAL);
        setProgress(player, "two_birds_one_arrow", true);
        var origin = test.absolutePos(new BlockPos(1, 4, 1));
        var target = origin.south(4);
        player.setPos(origin.getX() + .5, origin.getY() - 1.1, origin.getZ() + .5);
        player.setXRot(0);
        player.setYRot(0);
        var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var pick = new ItemStack(Items.DIAMOND_PICKAXE);
        pick.enchant(enchantments.getOrThrow(Enchantments.FORTUNE), 3);
        pick.setDamageValue(17);
        var oreLoot = level.getServer().getRandomSequence(Identifier.withDefaultNamespace("blocks/diamond_ore"));
        var mined = Stats.BLOCK_MINED.get(Blocks.DIAMOND_ORE);
        int before = player.getStats().getValue(mined);
        int maximum = 0;
        for (int seed = 1; seed <= 12; seed++) {
            level.setBlockAndUpdate(target, Blocks.DIAMOND_ORE.defaultBlockState());
            player.setItemInHand(InteractionHand.MAIN_HAND, pick.copy());
            oreLoot.setSeed(seed);
            test.assertTrue(player.gameMode.destroyBlock(target), "Hand mining harvested the control ore");
            int manual = collectBlockLoot(test, target, Items.DIAMOND, true);
            level.setBlockAndUpdate(target, Blocks.DIAMOND_ORE.defaultBlockState());
            oreLoot.setSeed(seed);
            fireMiningTool(test, player, target, pick);
            int shot = collectBlockLoot(test, target, Items.DIAMOND, true);
            test.assertValueEqual(shot, manual, "Fortune III matched hand mining for roll " + seed);
            maximum = Math.max(maximum, shot);
        }
        test.assertTrue(maximum > 1, "Fortune actually produced bonus diamonds");
        var silk = new ItemStack(Items.DIAMOND_PICKAXE);
        silk.enchant(enchantments.getOrThrow(Enchantments.SILK_TOUCH), 1);
        silk.setDamageValue(silk.getMaxDamage() - 1);
        level.setBlockAndUpdate(target, Blocks.DIAMOND_ORE.defaultBlockState());
        fireMiningTool(test, player, target, silk);
        test.assertValueEqual(collectBlockLoot(test, target, Items.DIAMOND_ORE, false), 1, "Silk Touch applies on the final use");
        test.assertValueEqual(player.getStats().getValue(mined) - before, 25, "Every ore was mined by the shooter");
        test.succeed();
    }

    @GameTest
    public void firedSilkShovelHarvestsGrass(GameTestHelper test) {
        var level = test.getLevel();
        var player = (ServerPlayer) test.makeMockServerPlayer(GameType.SURVIVAL);
        setProgress(player, "two_birds_one_arrow", true);
        var origin = test.absolutePos(new BlockPos(1, 4, 1));
        var target = origin.south(4);
        player.setPos(origin.getX() + .5, origin.getY() - 1.1, origin.getZ() + .5);
        player.setXRot(0);
        player.setYRot(0);
        level.setBlockAndUpdate(target, Blocks.GRASS_BLOCK.defaultBlockState());
        var shovel = new ItemStack(Items.IRON_SHOVEL);
        shovel.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        fireMiningTool(test, player, target, shovel);
        test.assertValueEqual(collectBlockLoot(test, target, Items.GRASS_BLOCK, false), 1, "Silk Touch preserves grass");
        test.succeed();
    }

    private static void fireMiningTool(GameTestHelper test, ServerPlayer player, BlockPos target, ItemStack tool) {
        var level = test.getLevel();
        var bow = new ItemStack(Items.CROSSBOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        player.setItemInHand(InteractionHand.OFF_HAND, tool.copy());
        chargeHeldCrossbow(player, InteractionHand.MAIN_HAND, bow);
        test.assertTrue(player.getOffhandItem().isEmpty(), "The charged tool left the inventory");
        fireHeldTool(test, player, InteractionHand.MAIN_HAND, bow);
        test.assertTrue(level.getBlockState(target).isAir(), "The fired tool mined the target block");
        var tools = level.getEntitiesOfClass(ItemEntity.class, new AABB(target).inflate(1), e -> e.getItem().is(tool.getItem()));
        var expected = tool.copy();
        expected.setDamageValue(tool.getDamageValue() + 1);
        if (expected.getDamageValue() == expected.getMaxDamage()) {
            test.assertTrue(tools.isEmpty(), "The broken tool left no duplicate tool");
        } else {
            test.assertTrue(tools.size() == 1 && ItemStack.matches(tools.getFirst().getItem(), expected),
                "The original enchantments and one use of wear were returned at impact");
            tools.getFirst().discard();
        }
    }

    private static void chargeHeldCrossbow(ServerPlayer player, InteractionHand hand, ItemStack bow) {
        var weapon = (CrossbowItem) bow.getItem();
        weapon.use(player.level(), player, hand);
        weapon.onUseTick(player.level(), player, bow, bow.getUseDuration(player) - CrossbowItem.getChargeDuration(bow, player) - 1);
        player.stopUsingItem();
    }

    private static void fireHeldTool(GameTestHelper test, ServerPlayer player, InteractionHand hand, ItemStack bow) {
        ((CrossbowItem) bow.getItem()).performShooting(player.level(), player, hand, bow, 3.15f, 0f, null);
        var shots = player.level().getEntitiesOfClass(CrossbowPayload.class, player.getBoundingBox().inflate(2));
        test.assertValueEqual(shots.size(), 1, "Exactly one physical tool is fired");
        var shot = shots.getFirst();
        for (int tick = 0; tick < 6 && !shot.isRemoved(); tick++) shot.tick();
    }

    private static int collectBlockLoot(GameTestHelper test, BlockPos pos, Item item, boolean grantsXp) {
        var area = new AABB(pos).inflate(1);
        var level = test.getLevel();
        int count = 0;
        for (var drop : level.getEntitiesOfClass(ItemEntity.class, area)) {
            test.assertTrue(drop.getItem().is(item), "Only the expected block loot dropped");
            count += drop.getItem().getCount();
            drop.discard();
        }
        var orbs = level.getEntitiesOfClass(ExperienceOrb.class, area);
        test.assertValueEqual(!orbs.isEmpty(), grantsXp, "Block XP follows the tool enchantment");
        orbs.forEach(ExperienceOrb::discard);
        return count;
    }

    @GameTest
    public void adventurePickRespectsCanBreak(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.ADVENTURE);
        var pos = test.absolutePos(new BlockPos(1, 3, 1));
        var pick = new ItemStack(Items.DIAMOND_PICKAXE);
        var stone = BlockPredicate.Builder.block().of(level.registryAccess().lookupOrThrow(Registries.BLOCK), Blocks.STONE).build();
        pick.set(DataComponents.CAN_BREAK, new AdventureModePredicate(List.of(stone)));
        var impact = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        level.setBlockAndUpdate(pos, Blocks.DIAMOND_ORE.defaultBlockState());
        new CrossbowPayload(level, player, pick.copy()).onHit(impact);
        test.assertTrue(level.getBlockState(pos).is(Blocks.DIAMOND_ORE), "Adventure protects blocks outside can_break");
        level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        new CrossbowPayload(level, player, pick.copy()).onHit(impact);
        test.assertTrue(level.getBlockState(pos).isAir(), "Adventure uses the fired tool's can_break permission");
        test.succeed();
    }

    @GameTest
    public void taggedToolsAndOres(GameTestHelper test) {
        var level = test.getLevel();
        var player = (ServerPlayer) test.makeMockServerPlayer(GameType.SURVIVAL);
        var pos = test.absolutePos(new BlockPos(1, 3, 1));
        var ore = BuiltInRegistries.BLOCK.getValue(PayloadFixtures.ORE);
        var pick = BuiltInRegistries.ITEM.getValue(PayloadFixtures.PICK);
        level.setBlockAndUpdate(pos, ore.defaultBlockState());
        test.assertTrue(CrossbowPayload.supports(new ItemStack(pick)), "A foreign tagged pickaxe loads");
        hit(test, player, pos, Items.WOODEN_PICKAXE);
        test.assertTrue(level.getBlockState(pos).is(ore), "The ore keeps its required tier");
        hit(test, player, pos, pick);
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1));
        test.assertTrue(level.getBlockState(pos).isAir() && drops.stream().anyMatch(e -> e.getItem().is(Items.DIAMOND))
            && drops.stream().anyMatch(e -> e.getItem().is(pick) && e.getItem().getDamageValue() == 1), "Foreign loot and tool wear");
        test.succeed();
    }

    @GameTest
    public void workAtImpact(GameTestHelper test) {
        var level = test.getLevel();
        var player = (ServerPlayer) test.makeMockServerPlayer(GameType.SURVIVAL);
        var pos = test.absolutePos(new BlockPos(1, 3, 1));
        player.setPos(Vec3.atCenterOf(pos.above(3)));
        var bow = new ItemStack(Items.CROSSBOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        level.setBlockAndUpdate(pos, Blocks.DIAMOND_ORE.defaultBlockState());
        hit(test, player, pos, Items.WOODEN_PICKAXE);
        test.assertTrue(level.getBlockState(pos).is(Blocks.DIAMOND_ORE), "Wrong tool tier leaves ore");
        hit(test, player, pos, Items.IRON_PICKAXE);
        test.assertTrue(level.getBlockState(pos).isAir(), "Correct pickaxe mines ore");
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1.5));
        test.assertTrue(drops.stream().anyMatch(e -> e.getItem().is(Items.DIAMOND)), "Correct loot drops");
        test.assertTrue(drops.stream().anyMatch(e -> e.getItem().is(Items.IRON_PICKAXE) && e.getItem().getDamageValue() == 1),
            "Pickaxe lands with one use of wear");
        level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
        hit(test, player, pos, Items.IRON_HOE);
        test.assertTrue(level.getBlockState(pos).is(Blocks.FARMLAND), "Hoe tills");
        hit(test, player, pos, Items.WHEAT_SEEDS);
        test.assertTrue(level.getBlockState(pos.above()).is(Blocks.WHEAT), "Seeds plant");
        level.removeBlock(pos.above(), false);
        level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        hit(test, player, pos, Items.REDSTONE_TORCH);
        test.assertTrue(level.getBlockState(pos.above()).is(Blocks.REDSTONE_TORCH), "Torch placed");
        level.setBlockAndUpdate(pos, Blocks.WOOL.white().defaultBlockState());
        hit(test, player, pos, Items.DYE.blue());
        test.assertTrue(level.getBlockState(pos).is(Blocks.WOOL.blue()), "Wool dyed");
        level.setBlockAndUpdate(pos, Blocks.CONCRETE_POWDER.white().defaultBlockState());
        hit(test, player, pos, Items.DYE.green());
        test.assertTrue(level.getBlockState(pos).is(Blocks.CONCRETE_POWDER.green()), "Powder dyed");
        level.removeBlock(pos.above(), false);
        level.setBlockAndUpdate(pos, Blocks.GRASS_BLOCK.defaultBlockState());
        hit(test, player, pos, Items.IRON_SHOVEL);
        test.assertTrue(level.getBlockState(pos).isAir(), "A shovel digs up the grass block");
        test.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1)).stream()
            .anyMatch(e -> e.getItem().is(Items.DIRT)), "Grass drops dirt for an ordinary shovel");
        level.setBlockAndUpdate(pos, Blocks.OAK_LOG.defaultBlockState());
        hit(test, player, pos, Items.IRON_AXE);
        test.assertTrue(level.getBlockState(pos).isAir(), "Axe harvests logs");
        level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
        hit(test, player, pos, Items.OAK_SAPLING);
        test.assertTrue(level.getBlockState(pos.above()).is(Blocks.OAK_SAPLING), "Sapling planted");
        level.removeBlock(pos.above(), false);
        level.setBlockAndUpdate(pos, Blocks.SHULKER_BOX.defaultBlockState());
        ((ShulkerBoxBlockEntity) level.getBlockEntity(pos)).setItem(0, new ItemStack(Items.EMERALD, 3));
        hit(test, player, pos, Items.DYE.red());
        var box = (ShulkerBoxBlockEntity) level.getBlockEntity(pos);
        test.assertTrue(box.getItem(0).is(Items.EMERALD) && box.getItem(0).getCount() == 3, "Dyed box keeps contents");
        test.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).stream()
            .noneMatch(e -> e.getItem().is(Items.EMERALD)), "No duplicate contents drop");
        var bed = Blocks.BED.white().defaultBlockState().setValue(AbstractBedBlock.FACING, Direction.EAST);
        level.setBlock(pos, bed.setValue(AbstractBedBlock.PART, BedPart.FOOT), 18);
        level.setBlock(pos.east(), bed.setValue(AbstractBedBlock.PART, BedPart.HEAD), 18);
        hit(test, player, pos.east(), Items.DYE.red());
        test.assertTrue(level.getBlockState(pos).is(Blocks.BED.red()) && level.getBlockState(pos.east()).is(Blocks.BED.red()), "Hitting the head recolors both halves");
        hit(test, player, pos, Items.DYE.blue());
        var foot = level.getBlockState(pos);
        var head = level.getBlockState(pos.east());
        test.assertTrue(foot.is(Blocks.BED.blue()) && head.is(Blocks.BED.blue()) && foot.getValue(AbstractBedBlock.PART) == BedPart.FOOT
            && head.getValue(AbstractBedBlock.PART) == BedPart.HEAD && foot.getValue(AbstractBedBlock.FACING) == Direction.EAST
            && head.getValue(AbstractBedBlock.FACING) == Direction.EAST, "Hitting the foot changes the color without moving the bed");
        level.setBlock(pos.east(), head.setValue(AbstractBedBlock.OCCUPIED, true), 18);
        hit(test, player, pos, Items.DYE.red());
        test.assertTrue(level.getBlockState(pos).is(Blocks.BED.blue()) && level.getBlockState(pos.east()).is(Blocks.BED.blue())
            && level.getBlockState(pos.east()).getValue(AbstractBedBlock.OCCUPIED), "An occupied bed is protected when hit at the foot");
        level.setBlockAndUpdate(pos, Blocks.VAULT.defaultBlockState());
        hit(test, player, pos, Items.OMINOUS_TRIAL_KEY);
        test.assertTrue(level.getBlockState(pos).getValue(VaultBlock.STATE) == VaultState.INACTIVE, "Wrong key leaves vault idle");
        hit(test, player, pos, Items.TRIAL_KEY);
        test.assertTrue(level.getBlockState(pos).getValue(VaultBlock.STATE) == VaultState.UNLOCKING, "Right key unlocks even outside detector range");
        var calf = new Cow(EntityTypes.COW, level);
        calf.setBaby(true);
        calf.setPos(Vec3.atCenterOf(pos));
        var flower = new CrossbowPayload(level, player, new ItemStack(Items.GOLDEN_DANDELION));
        flower.onHit(new EntityHitResult(calf));
        test.assertTrue(calf.isAgeLocked(), "Golden dandelion reaches the calf");
        test.assertTrue(player.getMainHandItem() == bow, "Impact restores original held item");
        test.succeed();
    }

    @GameTest
    public void dyedEquipmentByImpact(GameTestHelper test) {
        var level = test.getLevel();
        var shooter = (ServerPlayer)test.makeMockServerPlayer(GameType.SURVIVAL);
        var target = new net.minecraft.world.entity.monster.zombie.Zombie(EntityTypes.ZOMBIE, level);
        var feet = Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(1, 16, 1)));
        target.setPos(feet);
        target.setNoAi(true);
        level.addFreshEntity(target);
        var slots = List.of(net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
            net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET);
        var leather = List.of(Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS);
        double[] heights = {0.88, 0.62, 0.32, 0.12};
        for (int i = 0; i < slots.size(); i++) {
            var piece = new ItemStack(leather.get(i));
            piece.setDamageValue(4);
            piece.set(DataComponents.CUSTOM_NAME, Component.literal("Worn leather"));
            target.setItemSlot(slots.get(i), piece);
        }
        for (int i = 0; i < slots.size(); i++) {
            var shot = new CrossbowPayload(level, shooter, new ItemStack(Items.DYE.red()));
            shot.setPos(feet.add(-2, target.getBbHeight() * heights[i], 0));
            shot.setNoGravity(true);
            shot.setDeltaMovement(3, 0, 0);
            level.addFreshEntity(shot);
            shot.tick();
            test.assertTrue(shot.isRemoved(), "Dye must reach the actual equipment target in flight");
            for (int j = 0; j < slots.size(); j++) {
                var worn = target.getItemBySlot(slots.get(j));
                test.assertTrue(worn.has(DataComponents.DYED_COLOR) == (j <= i) && worn.getDamageValue() == 4
                    && worn.has(DataComponents.CUSTOM_NAME), "Only the struck leather item changes colour");
            }
        }
        var head = slots.getFirst();
        target.setItemSlot(head, new ItemStack(Items.IRON_HELMET));
        var missed = new CrossbowPayload(level, shooter, new ItemStack(Items.DYE.blue()));
        missed.onHit(new EntityHitResult(target, feet.add(0, target.getBbHeight() * 0.9, 0)));
        test.assertTrue(!target.getItemBySlot(head).has(DataComponents.DYED_COLOR) && level.getEntitiesOfClass(ItemEntity.class,
            target.getBoundingBox().inflate(1), e -> e.getItem().is(Items.DYE.blue())).size() == 1,
            "An iron helmet returns the dye and does not redirect it to the chest");
        target.discard();
        test.succeed();
    }

    @GameTest
    public void dyeShotsOnConcrete(GameTestHelper test) {
        var level = test.getLevel();
        var player = (ServerPlayer)test.makeMockServerPlayer(GameType.SURVIVAL);
        var pos = test.absolutePos(new BlockPos(1, 16, 1));
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        var dye = new ItemStack(Items.DYE.red());
        dye.set(DataComponents.CUSTOM_NAME, Component.literal("Test pigment"));
        for (var family : List.of(Blocks.CONCRETE_POWDER, Blocks.CONCRETE, Blocks.CONCRETE_STAIRS, Blocks.CONCRETE_SLAB)) {
            var before = family.blue().defaultBlockState();
            level.setBlockAndUpdate(pos, before);
            var shot = new CrossbowPayload(level, player, dye.copy());
            shot.setPos(Vec3.atBottomCenterOf(pos).add(-2, 0.25, 0));
            shot.setNoGravity(true);
            shot.setDeltaMovement(3, 0, 0);
            level.addFreshEntity(shot);
            shot.tick();
            test.assertTrue(shot.isRemoved(), "Dye reaches the concrete target");
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2), e -> e.getItem().is(dye.getItem()));
            if (family == Blocks.CONCRETE_POWDER) {
                test.assertTrue(level.getBlockState(pos).is(family.red()) && drops.isEmpty(), "Loose powder takes the dye");
            } else {
                test.assertTrue(level.getBlockState(pos) == before, "Hardened concrete keeps its state: " + before);
                test.assertTrue(drops.size() == 1 && ItemStack.matches(drops.getFirst().getItem(), dye),
                    "One original dye lands at the rejected target: " + before);
                drops.getFirst().discard();
            }
        }
        test.succeed();
    }

    @GameTest
    public void dyeTargetsFromInventory(GameTestHelper test) {
        var player = (ServerPlayer)test.makeMockServerPlayer(GameType.SURVIVAL);
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(1, 15, 1));
        var stripe = level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN).getOrThrow(BannerPatterns.STRIPE_CENTER);
        var patterns = new BannerPatternLayers(List.of(new BannerPatternLayers.Layer(stripe, DyeColor.BLUE)));
        for (var family : List.of(Blocks.WOOL, Blocks.WOOL_STAIRS, Blocks.WOOL_SLAB, Blocks.CARPET, Blocks.CONCRETE_POWDER,
            Blocks.DYED_CANDLE, Blocks.BANNER, Blocks.WALL_BANNER)) {
            level.setBlock(pos, family.white().defaultBlockState(), 18);
            if (level.getBlockEntity(pos) instanceof BannerBlockEntity banner) {
                var decorated = new ItemStack(Items.BANNER.white());
                decorated.set(DataComponents.BANNER_PATTERNS, patterns);
                decorated.set(DataComponents.CUSTOM_NAME, Component.literal("Workshop"));
                banner.applyComponentsFromItemStack(decorated);
            }
            hit(test, player, pos, Items.DYE.red());
            test.assertTrue(level.getBlockState(pos).is(family.red()), "Recolour " + family.white());
            if (level.getBlockEntity(pos) instanceof BannerBlockEntity banner)
                test.assertTrue(banner.getBaseColor() == DyeColor.RED && patterns.equals(banner.getPatterns())
                    && banner.getName().getString().equals("Workshop"), "Banner cloth changes colour and keeps its pattern and name");
        }
        var cushion = new net.minecraft.world.entity.decoration.Cushion(EntityTypes.CUSHION, level);
        cushion.setPos(Vec3.atBottomCenterOf(pos.above()));
        level.addFreshEntity(cushion);
        var shot = new CrossbowPayload(level, player, new ItemStack(Items.DYE.purple()));
        shot.setPos(cushion.getBoundingBox().getCenter().add(-2, 0, 0));
        shot.setNoGravity(true);
        shot.setDeltaMovement(3, 0, 0);
        level.addFreshEntity(shot);
        shot.tick();
        test.assertTrue(cushion.getColor() == DyeColor.PURPLE && cushion.isAlive(), "A placed cushion is dyed in flight");
        cushion.discard();
        test.succeed();
    }

    private static void hit(GameTestHelper test, ServerPlayer player, BlockPos pos, Item item) {
        var shot = new CrossbowPayload(test.getLevel(), player, new ItemStack(item));
        shot.onHit(new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false));
    }
}
