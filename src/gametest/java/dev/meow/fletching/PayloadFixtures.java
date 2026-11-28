package dev.meow.fletching;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class PayloadFixtures implements ModInitializer {
    static final ResourceKey<Item> PICK = ResourceKey.create(Registries.ITEM,
        Identifier.fromNamespaceAndPath("meow_fletching_test", "test_pickaxe"));
    static final ResourceKey<Block> ORE = ResourceKey.create(Registries.BLOCK,
        Identifier.fromNamespaceAndPath("meow_fletching_test", "test_ore"));

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.ITEM, PICK, new Item(new Item.Properties().setId(PICK).pickaxe(ToolMaterial.IRON, 1, -2.8f)));
        Registry.register(BuiltInRegistries.BLOCK, ORE, new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.DIAMOND_ORE)
            .setId(ORE).overrideLootTable(Blocks.DIAMOND_ORE.getLootTable())));
    }
}
