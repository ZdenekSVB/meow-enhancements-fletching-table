package dev.meow.fletching;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.Vec3;

public final class MobArrowLootTest {
    @GameTest
    public void deathDropsMatchActualShotsAndVanillaLooting(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absoluteVec(new Vec3(1, 12, 1));
        var target = EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
        target.setPos(pos.add(6, 0, 0));
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var sword = Items.IRON_SWORD.getDefaultInstance();
        var source = level.damageSources().playerAttack(player);
        boolean zero = false, bonus = false, gem = false;
        for (int trial = 0; trial < 48; trial++) {
            if (trial == 24) sword.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING), 3);
            player.setItemInHand(InteractionHand.MAIN_HAND, sword);
            long seed = 0x632BE59BD9B4E019L * (trial + 1);
            var skeleton = new Skeleton(EntityTypes.SKELETON, level) {
                @Override public long getLootTableSeed() { return seed; }
            };
            skeleton.setPos(pos);
            skeleton.setItemSlot(EquipmentSlot.MAINHAND, Items.BOW.getDefaultInstance());
            skeleton.getRandom().setSeed(seed);
            level.addFreshEntity(skeleton);
            skeleton.performRangedAttack(target, 1);
            var shot = level.getEntitiesOfClass(Arrow.class, skeleton.getBoundingBox().inflate(3), a -> a.getOwner() == skeleton).getFirst();
            var ammo = shot.getPickupItemStackOrigin().copy();
            shot.discard();
            skeleton.getProjectile(skeleton.getMainHandItem()); // Checking a future shot must not replace the last one.
            var table = level.getServer().reloadableRegistries().getLootTable(skeleton.getLootTable().orElseThrow());
            var params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, skeleton)
                .withParameter(LootContextParams.ORIGIN, pos).withParameter(LootContextParams.DAMAGE_SOURCE, source)
                .withParameter(LootContextParams.ATTACKING_ENTITY, player).withParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, player)
                .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player).create(LootContextParamSets.ENTITY);
            var vanilla = table.getRandomItems(params, seed);
            var area = skeleton.getBoundingBox().inflate(1);
            skeleton.hurtServer(level, source, 100);
            int arrows = 0, bones = 0;
            for (var drop : level.getEntitiesOfClass(ItemEntity.class, area)) {
                var stack = drop.getItem();
                if (Quiver.isArrow(stack)) {
                    test.assertTrue(ItemStack.isSameItemSameComponents(ammo, stack), "Death returns the fired shaft, head and inlay");
                    gem |= ArrowInlays.of(stack).level(ArrowInlays.Kind.AMETHYST) > 0;
                    arrows += stack.getCount();
                }
                if (stack.is(Items.BONE)) bones += stack.getCount();
                drop.discard();
            }
            int expected = vanilla.stream().filter(s -> s.is(Items.ARROW)).mapToInt(ItemStack::getCount).sum();
            test.assertValueEqual(arrows, expected, "Arrow quantity matches the original table and Looting");
            test.assertValueEqual(bones, vanilla.stream().filter(s -> s.is(Items.BONE)).mapToInt(ItemStack::getCount).sum(), "Other loot unchanged");
            zero |= arrows == 0;
            bonus |= arrows > 2;
            skeleton.discard();
        }
        test.assertTrue(zero && bonus && gem, "Includes zero-arrow deaths, Looting bonus arrows and amethyst drops");
        test.succeed();
    }

    @GameTest
    public void fallbackAndSavedAmmunition(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absoluteVec(new Vec3(1, 12, 1));
        var target = EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
        target.setPos(pos.add(6, 0, 0));
        for (var type : List.of(EntityTypes.STRAY, EntityTypes.BOGGED, EntityTypes.PARCHED)) {
            AbstractSkeleton mob = type.create(level, EntitySpawnReason.COMMAND);
            mob.setPos(pos);
            mob.setItemSlot(EquipmentSlot.MAINHAND, Items.BOW.getDefaultInstance());
            var before = replaceArrow(mob);
            mob.performRangedAttack(target, 1);
            var shot = level.getEntitiesOfClass(Arrow.class, mob.getBoundingBox().inflate(3), a -> a.getOwner() == mob).getFirst();
            test.assertTrue(before.is(Items.TIPPED_ARROW) && before.get(DataComponents.POTION_CONTENTS) != null
                && before.get(DataComponents.POTION_CONTENTS).equals(shot.getPickupItemStackOrigin().get(DataComponents.POTION_CONTENTS)),
                "Before its first shot the variant already drops the effects it will shoot");
            test.assertTrue(ItemStack.matches(before, replaceArrow(mob)), "Same tipped drop after firing");
            shot.discard();
        }
        var skeleton = EntityTypes.SKELETON.create(level, EntitySpawnReason.COMMAND);
        skeleton.setPos(pos);
        skeleton.setItemSlot(EquipmentSlot.MAINHAND, Items.BOW.getDefaultInstance());
        var named = Items.SPECTRAL_ARROW.getDefaultInstance();
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Recovered shot"));
        skeleton.setItemSlot(EquipmentSlot.OFFHAND, named);
        test.assertTrue(ItemStack.isSameItemSameComponents(named, replaceArrow(skeleton)), "Unfired hand ammunition wins over generated ammo");
        skeleton.performRangedAttack(target, 1);
        skeleton.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        skeleton.saveWithoutId(saved);
        var restored = EntityTypes.SKELETON.create(level, EntitySpawnReason.COMMAND);
        restored.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
        test.assertTrue(ItemStack.isSameItemSameComponents(named, replaceArrow(restored)), "Last actual arrow and its name survive save/load");
        var pillager = EntityTypes.PILLAGER.create(level, EntitySpawnReason.COMMAND);
        var crossbow = Items.CROSSBOW.getDefaultInstance();
        var barbed = ArrowInlays.apply(MeowFletching.BARBED.getDefaultInstance(), Items.AMETHYST_SHARD.getDefaultInstance()).result();
        crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.ofNonEmpty(List.of(barbed)));
        pillager.setItemSlot(EquipmentSlot.MAINHAND, crossbow);
        test.assertTrue(ItemStack.isSameItemSameComponents(barbed, replaceArrow(pillager)), "Loaded crossbow supplies ammo when its table rolls arrows");
        var drops = new ArrayList<ItemStack>();
        for (int i = 0; i < 16; i++) pillager.dropFromLootTable(level, level.damageSources().generic(), true, pillager.getLootTable().orElseThrow(), drops::add);
        test.assertTrue(drops.stream().noneMatch(Quiver::isArrow), "Pillager loot does not gain an arrow roll");
        test.succeed();
    }

    private static ItemStack replaceArrow(Mob mob) {
        var drops = new ArrayList<ItemStack>();
        MobArrows.matchArrowDrops(mob, drops::add).accept(new ItemStack(Items.ARROW, 2));
        return drops.getFirst();
    }
}
