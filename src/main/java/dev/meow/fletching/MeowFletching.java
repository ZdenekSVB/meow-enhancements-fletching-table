package dev.meow.fletching;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.DispenserBlock;
import net.minecraft.item.ArrowItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.util.Identifier;

public final class MeowFletching implements ModInitializer {
    public static final String ID = "meow_fletching";
    public static final ArrowItem WOODEN = arrow("wooden_arrow");
    public static final ArrowItem FEATHERED = arrow("feathered_wooden_arrow");
    public static final ArrowItem FLINT = arrow("unfletched_flint_arrow");
    public static final Item FLINT_POINT = part("flint_point");
    public static final Item FLETCHING = part("fletching");
    public static final ScreenHandlerType<FletchingMenu> MENU = Registry.register(
        Registries.SCREEN_HANDLER, Identifier.of(ID, "table"),
        new ScreenHandlerType<>(FletchingMenu::new, FeatureFlags.VANILLA_FEATURES));

    private static ArrowItem arrow(String name) {
        return Registry.register(Registries.ITEM, Identifier.of(ID, name), new ArrowItem(new Item.Settings()));
    }

    private static Item part(String name) {
        return Registry.register(Registries.ITEM, Identifier.of(ID, name), new Item(new Item.Settings()));
    }

    @Override
    public void onInitialize() {
        for (ArrowItem arrow : new ArrowItem[]{WOODEN, FEATHERED, FLINT}) {
            DispenserBlock.registerProjectileBehavior(arrow);
        }
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries ->
            entries.addAfter(Items.ARROW, WOODEN, FEATHERED, FLINT));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(entries ->
            entries.addAfter(Items.FLINT, FLINT_POINT, FLETCHING));
    }
}
