package dev.meow.fletching;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Hooks for other mods (POP): structure chests, knives and stronger pickaxes by tag, illager archers by tag. */
public final class ModCompatTest {
    @GameTest
    public void structureChestsGetThemedPatterns(GameTestHelper test) {
        test.assertTrue(StructureLoot.pattern("nova_structures:chests/illager_camp") == MeowFletching.PIERCING_PATTERN,
            "Dungeons and Taverns illager camp gives the piercing pattern");
        test.assertTrue(StructureLoot.pattern("formationsnether:blackstone_castle") == MeowFletching.EMBER_PATTERN,
            "a Nether castle gives the ember pattern");
        test.assertTrue(StructureLoot.pattern("mes:end_rare") == MeowFletching.RIFT_PATTERN, "an End chest gives the rift pattern");
        test.assertTrue(StructureLoot.pattern("totw_modded:tower_chest") == MeowFletching.CROSSWIND_PATTERN,
            "a tower top gives the crosswind pattern");
        test.assertTrue(StructureLoot.pattern("minecraft:chests/simple_dungeon") == null, "vanilla chests are left alone");
        test.assertTrue(StructureLoot.size() >= 40, "the list covers all chosen structure mods");
        test.succeed();
    }

    @GameTest
    public void toolTagsStillTakeVanillaTools(GameTestHelper test) {
        test.assertTrue(BenchTool.BLADE.accepts(new ItemStack(Items.IRON_SWORD)), "swords still trim feathers");
        test.assertFalse(BenchTool.BLADE.accepts(new ItemStack(Items.STICK)), "a stick is no blade");
        test.assertTrue(BenchTool.canShape(new ItemStack(Items.NETHERITE_PICKAXE), HeadMaterial.NETHERITE),
            "the vanilla netherite pickaxe still shapes netherite heads");
        test.assertFalse(BenchTool.canShape(new ItemStack(Items.DIAMOND_PICKAXE), HeadMaterial.NETHERITE),
            "a diamond pickaxe does not");
        test.succeed();
    }

    @GameTest
    public void illagerArchersShootTheRaiderMix(GameTestHelper test) {
        test.assertTrue(EntityTypes.PILLAGER.builtInRegistryHolder().is(MobArrows.RAIDER_ARCHERS), "pillagers are raider archers");
        test.assertTrue(EntityTypes.ILLUSIONER.builtInRegistryHolder().is(MobArrows.RAIDER_ARCHERS), "so is the illusioner");
        test.assertFalse(EntityTypes.SKELETON.builtInRegistryHolder().is(MobArrows.RAIDER_ARCHERS), "skeletons keep their own mix");
        var illusioner = test.spawn(EntityTypes.ILLUSIONER, 1, 2, 1);
        var ammo = illusioner.getProjectile(new ItemStack(Items.BOW));
        test.assertTrue(ammo.is(net.minecraft.tags.ItemTags.ARROWS), "the illusioner draws an arrow, got " + ammo);
        test.succeed();
    }

    /**
     * OmniCrossbow (K10, runs with -PwithMods): its Omni enchantment lets a crossbow shoot any item. Our crossbow
     * payloads (tools, dyes, torches...) must still load and fly as our payload without Omni; with Omni OmniCrossbow decides.
     */
    @GameTest
    public void omniCrossbowKeepsOurPayload(GameTestHelper test) {
        if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("omnicrossbow")) { test.succeed(); return; }
        var level = test.getLevel();
        var omni = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
            .getOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENCHANTMENT,
                net.minecraft.resources.Identifier.fromNamespaceAndPath("omnicrossbow", "omni")));
        for (boolean enchanted : new boolean[]{false, true}) {
            var player = (net.minecraft.server.level.ServerPlayer) test.makeMockServerPlayer(net.minecraft.world.level.GameType.SURVIVAL);
            player.setPos(net.minecraft.world.phys.Vec3.atCenterOf(test.absolutePos(new net.minecraft.core.BlockPos(1, 3, 1))));
            var bow = new ItemStack(Items.CROSSBOW);
            if (enchanted) bow.enchant(omni, 1);
            var torches = new ItemStack(Items.TORCH, 3);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, bow);
            player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, torches);
            var weapon = (net.minecraft.world.item.CrossbowItem) bow.getItem();
            weapon.use(level, player, net.minecraft.world.InteractionHand.MAIN_HAND);
            weapon.onUseTick(level, player, bow, bow.getUseDuration(player)
                - net.minecraft.world.item.CrossbowItem.getChargeDuration(bow, player) - 1);
            var charge = bow.get(net.minecraft.core.component.DataComponents.CHARGED_PROJECTILES);
            test.assertTrue(charge != null && charge.contains(Items.TORCH) && torches.getCount() == 2,
                "Crossbow " + (enchanted ? "with" : "without") + " Omni loads one torch, got " + charge + ", left " + torches.getCount());
            weapon.performShooting(level, player, net.minecraft.world.InteractionHand.MAIN_HAND, bow, 3.15f, 0f, null);
            var near = player.getBoundingBox().inflate(3);
            var ours = level.getEntitiesOfClass(CrossbowPayload.class, near);
            var all = level.getEntities(player, near, e -> !(e instanceof net.minecraft.world.entity.player.Player));
            // Without Omni the torch is our payload; with Omni the player chose OmniCrossbow's behavior for it.
            test.assertValueEqual(ours.size(), enchanted ? 0 : 1, "Crossbow " + (enchanted ? "with" : "without") + " Omni, saw " + all);
            test.assertValueEqual(all.size(), 1, "Exactly one projectile, saw " + all);
            all.forEach(net.minecraft.world.entity.Entity::discard);
        }
        test.succeed();
    }

    /**
     * Multi Tools (K10, runs with the mod present): its slime bow shoots its own free arrows and never takes ammunition,
     * so it must leave the player's arrows and our quiver draw alone.
     */
    @GameTest
    public void multiToolsSlimeBowLeavesOurArrows(GameTestHelper test) {
        if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("ts_multitools")) { test.succeed(); return; }
        var level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel(); // Multi Tools sends packets, so the player needs a connection
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.totalExperience = 50;
        var slime = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(
            net.minecraft.resources.Identifier.fromNamespaceAndPath("tokorotenslime", "slime")).getDefaultInstance();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, slime);
        player.getInventory().setItem(5, new ItemStack(Items.ARROW, 16));
        slime.getItem().use(level, player, net.minecraft.world.InteractionHand.MAIN_HAND);
        test.assertTrue(player.isUsingItem(), "The slime bow draws");
        slime.getItem().releaseUsing(slime, level, player, slime.getUseDuration(player) - 60);
        var arrows = level.getEntitiesOfClass(net.minecraft.world.entity.projectile.arrow.AbstractArrow.class, player.getBoundingBox().inflate(3), arrow -> arrow.getOwner() == player);
        test.assertValueEqual(arrows.size(), 1, "The slime bow shot one arrow");
        test.assertValueEqual(player.getInventory().getItem(5).getCount(), 16, "Our arrows stay in the inventory");
        arrows.forEach(net.minecraft.world.entity.Entity::discard);
        test.succeed();
    }
}
