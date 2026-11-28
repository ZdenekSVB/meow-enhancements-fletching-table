package dev.meow.fletching;

import com.mojang.serialization.Codec;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.component.ItemContainerContents;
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
    public static final DataComponentType<Integer> POCKET = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.fromNamespaceAndPath(ID, "quiver_pocket"), DataComponentType.<Integer>builder()
            .persistent(Codec.intRange(Quiver.SINGLE, Quiver.POCKETS - 1)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DataComponentType<Integer> COMPARTMENTS = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.fromNamespaceAndPath(ID, "quiver_compartments"), DataComponentType.<Integer>builder()
            .persistent(Codec.intRange(1, Quiver.POCKETS)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DataComponentType<PocketOrder> POCKET_ORDER = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.fromNamespaceAndPath(ID, "pocket_order"), DataComponentType.<PocketOrder>builder()
            .persistent(PocketOrder.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(PocketOrder.CODEC)).build());
    public static final Item QUIVER = Registry.register(BuiltInRegistries.ITEM, Identifier.fromNamespaceAndPath(ID, "quiver"),
        new QuiverItem(properties("quiver").stacksTo(1).component(POCKET, Quiver.SINGLE).component(DataComponents.CONTAINER, ItemContainerContents.EMPTY)));
    public static final MenuType<FletchingMenu> MENU = Registry.register(
        BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath(ID, "table"),
        new MenuType<>(FletchingMenu::new, FeatureFlags.VANILLA_SET));
    public static final MenuType<QuiverMenu> QUIVER_MENU = Registry.register(
        BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath(ID, "quiver"),
        new ExtendedMenuType<>(QuiverMenu::new, QuiverMenu.OpeningData.CODEC));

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
        PayloadTypeRegistry.serverboundPlay().register(QuiverPriority.Update.TYPE, QuiverPriority.Update.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(QuiverPriority.Update.TYPE, (packet, context) ->
            context.player().setAttached(QuiverPriority.PREFERENCE, packet.priority()));
        PayloadTypeRegistry.serverboundPlay().register(CycleQuiverPayload.TYPE, StreamCodec.unit(CycleQuiverPayload.INSTANCE));
        ServerPlayNetworking.registerGlobalReceiver(CycleQuiverPayload.TYPE, (packet, context) -> Quiver.cycle(context.player()));
        PayloadTypeRegistry.serverboundPlay().register(CycleQuiverSlotPayload.TYPE, CycleQuiverSlotPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(CycleQuiverSlotPayload.TYPE, (packet, context) -> packet.apply(context.player()));
        for (ArrowItem arrow : new ArrowItem[]{WOODEN, FEATHERED, FLINT}) {
            DispenserBlock.registerProjectileBehavior(arrow);
        }
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(entries ->
            entries.insertAfter(Items.ARROW, WOODEN, FEATHERED, FLINT, QUIVER));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(entries ->
            entries.insertAfter(Items.FLINT, FLINT_POINT, FLETCHING));
    }
}
