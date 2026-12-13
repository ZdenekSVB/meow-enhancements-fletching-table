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
}
