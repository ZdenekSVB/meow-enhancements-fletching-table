package dev.meow.fletching;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Registry;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;

public final class MeowFletching implements ModInitializer {
    public static final String ID = "meow_fletching";
    public static final ArrowItem WOODEN = arrow("wooden_arrow");
    public static final ArrowItem FEATHERED = arrow("feathered_wooden_arrow");
    public static final ArrowItem FLINT = arrow("unfletched_flint_arrow");
    public static final Item FLINT_POINT = part("flint_point");
    public static final Item FLETCHING = part("fletching");
    public static final MenuType<FletchingMenu> MENU = Registry.register(
        BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath(ID, "table"),
        new MenuType<>(FletchingMenu::new, FeatureFlags.VANILLA_SET));

    private static Item.Properties properties(String name) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(ID, name)));
    }

    private static ArrowItem arrow(String name) {
        return Registry.register(BuiltInRegistries.ITEM, Identifier.fromNamespaceAndPath(ID, name), new ArrowItem(properties(name)));
    }

    private static Item part(String name) {
        return Registry.register(BuiltInRegistries.ITEM, Identifier.fromNamespaceAndPath(ID, name), new Item(properties(name)));
    }

    @Override
    public void onInitialize() {
        for (ArrowItem arrow : new ArrowItem[]{WOODEN, FEATHERED, FLINT}) {
            DispenserBlock.registerProjectileBehavior(arrow);
        }
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(entries ->
            entries.insertAfter(Items.ARROW, WOODEN, FEATHERED, FLINT));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(entries ->
            entries.insertAfter(Items.FLINT, FLINT_POINT, FLETCHING));
    }
}
