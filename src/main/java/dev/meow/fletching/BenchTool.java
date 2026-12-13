package dev.meow.fletching;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

public enum BenchTool {
    PICK(ItemTags.PICKAXES, Items.STONE_PICKAXE),
    // Swords, and knives from other mods (Farmer's Delight) through #c:tools/knife.
    BLADE(TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MeowFletching.ID, "blades")), Items.WOODEN_SWORD),
    AXE(ItemTags.AXES, Items.WOODEN_AXE);

    private static final TagKey<Item> NETHERITE_PICKS = TagKey.create(Registries.ITEM,
        Identifier.fromNamespaceAndPath(MeowFletching.ID, "netherite_pickaxes"));
    private final TagKey<Item> tag;
    public final Item example;
    BenchTool(TagKey<Item> tag, Item example) { this.tag = tag; this.example = example; }
    public boolean accepts(ItemStack stack) { return stack.is(tag); }

    public static boolean canShape(ItemStack tool, HeadMaterial head) {
        if (!PICK.accepts(tool)) return false;
        return switch (head) {
            case FLINT -> tool.isCorrectToolForDrops(Blocks.IRON_ORE.defaultBlockState());
            case IRON -> tool.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState());
            case DIAMOND -> tool.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState());
            case NETHERITE -> tool.is(NETHERITE_PICKS);
        };
    }
}
