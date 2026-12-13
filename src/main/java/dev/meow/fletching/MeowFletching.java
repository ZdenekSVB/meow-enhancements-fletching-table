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
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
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
    public static final Item PIERCING_POINT = part("piercing_point");
    public static final Item BARBED_POINT = part("barbed_point");
    public static final ArrowItem PIERCING = arrow("piercing_arrow");
    public static final ArrowItem BARBED = arrow("barbed_arrow");
    public static final ArrowItem UNFLETCHED_PIERCING = arrow("unfletched_piercing_arrow");
    public static final ArrowItem UNFLETCHED_BARBED = arrow("unfletched_barbed_arrow");
    public static final Item FLETCHING = part("fletching");
    public static final Item BOOSTED_FLETCHING = part("boosted_fletching");
    public static final Item WIND_FEATHER = part("wind_feather");
    public static final Item CURRENT_FLETCHING = part("current_fletching");
    public static final DataComponentType<net.minecraft.util.Unit> CURRENT_FLIGHT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.fromNamespaceAndPath(ID, "current_flight"), DataComponentType.<net.minecraft.util.Unit>builder()
            .persistent(net.minecraft.util.Unit.CODEC).networkSynchronized(StreamCodec.unit(net.minecraft.util.Unit.INSTANCE)).build());
    public static final DataComponentType<ArrowInlays> INLAYS = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.fromNamespaceAndPath(ID, "arrow_inlays"), DataComponentType.<ArrowInlays>builder()
            .persistent(ArrowInlays.CODEC).networkSynchronized(ByteBufCodecs.fromCodecTrusted(ArrowInlays.CODEC)).build());
    public static final DataComponentType<net.minecraft.util.Unit> BOOSTED_FLIGHT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.fromNamespaceAndPath(ID, "boosted_flight"), DataComponentType.<net.minecraft.util.Unit>builder()
            .persistent(net.minecraft.util.Unit.CODEC).networkSynchronized(StreamCodec.unit(net.minecraft.util.Unit.INSTANCE)).build());
    public static final Item BLAZE_VANE = part("blaze_vane");
    public static final Item BLAZE_FEATHER = part("blaze_feather");
    public static final DataComponentType<net.minecraft.util.Unit> BLAZE_FLIGHT = flight("blaze_flight");
    public static final Item MAGMA_VANE = part("magma_vane");
    public static final Item MAGMA_FEATHER = part("magma_feather");
    public static final DataComponentType<net.minecraft.util.Unit> MAGMA_FLIGHT = flight("magma_flight");
    public static final Item CHORUS_VANE = part("chorus_vane");
    public static final Item CHORUS_FEATHER = part("chorus_feather");
    public static final DataComponentType<net.minecraft.util.Unit> CHORUS_FLIGHT = flight("chorus_flight");
    public static final Item PHANTOM_VANE = part("phantom_vane");
    public static final Item PHANTOM_FEATHER = part("phantom_feather");
    public static final DataComponentType<net.minecraft.util.Unit> PHANTOM_FLIGHT = flight("phantom_flight");
    public static final Item SHULKER_VANE = part("shulker_vane");
    public static final Item SHULKER_FEATHER = part("shulker_feather");
    public static final DataComponentType<net.minecraft.util.Unit> SHULKER_FLIGHT = flight("shulker_flight");
    public static final Item BARBED_PATTERN = part("barbed_pattern");
    public static final Item PIERCING_PATTERN = part("piercing_pattern");
    public static final Item EMBER_PATTERN = part("ember_trail_pattern");
    public static final Item CROSSWIND_PATTERN = part("crosswind_pattern");
    public static final Item PULSE_PATTERN = part("redstone_pulse_pattern");
    public static final Item RIFT_PATTERN = part("rift_strike_pattern");
    public static final Item STORAGE_PLAN = part("storage_plan");
    public static final Item INLAY_PLAN = part("inlay_plan");
    public static final Item QUIVER_PLAN = part("quiver_plan");
    public static final DataComponentType<net.minecraft.util.Unit> ATTUNED = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.fromNamespaceAndPath(ID, "attuned_shaft"), DataComponentType.<net.minecraft.util.Unit>builder()
            .persistent(net.minecraft.util.Unit.CODEC).networkSynchronized(StreamCodec.unit(net.minecraft.util.Unit.INSTANCE)).build());
    public static final DataComponentType<Integer> ATTUNEMENT_REFUND = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.fromNamespaceAndPath(ID, "attunement_refund"), DataComponentType.<Integer>builder()
            .persistent(Codec.intRange(0, Integer.MAX_VALUE)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DataComponentType<Integer> POCKET = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.fromNamespaceAndPath(ID, "quiver_pocket"), DataComponentType.<Integer>builder()
            .persistent(Codec.intRange(Quiver.SINGLE, Quiver.POCKETS - 1)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DataComponentType<Integer> COMPARTMENTS = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.fromNamespaceAndPath(ID, "quiver_compartments"), DataComponentType.<Integer>builder()
            .persistent(Codec.intRange(1, Quiver.POCKETS)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DataComponentType<PocketOrder> POCKET_ORDER = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.fromNamespaceAndPath(ID, "pocket_order"), DataComponentType.<PocketOrder>builder()
            .persistent(PocketOrder.CODEC).networkSynchronized(ByteBufCodecs.fromCodecTrusted(PocketOrder.CODEC)).build());
    public static final DataComponentType<QuiverPaint> QUIVER_PAINT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.fromNamespaceAndPath(ID, "quiver_paint"), DataComponentType.<QuiverPaint>builder()
            .persistent(QuiverPaint.CODEC).networkSynchronized(ByteBufCodecs.fromCodecTrusted(QuiverPaint.CODEC)).build());
    public static final Item ANCIENT_QUIVER_CLASP = part("ancient_quiver_clasp");
    public static final QuiverItem QUIVER = quiver("quiver", 64);
    public static final QuiverItem COPPER_QUIVER = quiver("copper_quiver", 128);
    public static final QuiverItem GOLD_QUIVER = quiver("gold_quiver", 192);
    public static final QuiverItem EMERALD_QUIVER = quiver("emerald_quiver", 256);
    public static final QuiverItem ECHO_QUIVER = quiver("echo_quiver", 512);
    public static final ResourceKey<CreativeModeTab> CREATIVE_TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB,
        Identifier.fromNamespaceAndPath(ID, "fletching"));
    public static final ResourceKey<CreativeModeTab> ARROWS_TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB,
        Identifier.fromNamespaceAndPath(ID, "arrows"));
    public static final MenuType<FletchingMenu> MENU = Registry.register(
        BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath(ID, "table"),
        new MenuType<>(FletchingMenu::new, FeatureFlags.VANILLA_SET));
    public static final MenuType<QuiverMenu> QUIVER_MENU = Registry.register(
        BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath(ID, "quiver"),
        new ExtendedMenuType<>(QuiverMenu::new, QuiverMenu.OpeningData.CODEC));

    private static Item.Properties properties(String name) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(ID, name)));
    }

    private static QuiverItem quiver(String name, int capacity) {
        return Registry.register(BuiltInRegistries.ITEM, Identifier.fromNamespaceAndPath(ID, name),
            new QuiverItem(properties(name).stacksTo(1).component(POCKET, Quiver.SINGLE)
                .component(DataComponents.CONTAINER, ItemContainerContents.EMPTY), capacity));
    }

    static ArrowItem arrow(String name) {
        return Registry.register(BuiltInRegistries.ITEM, Identifier.fromNamespaceAndPath(ID, name), new ArrowItem(properties(name).dispensed(net.minecraft.core.dispenser.DispenseBehaviorIds.DEFAULT_PROJECTILE)));
    }

    private static DataComponentType<net.minecraft.util.Unit> flight(String name) {
        return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Identifier.fromNamespaceAndPath(ID, name),
            DataComponentType.<net.minecraft.util.Unit>builder().persistent(net.minecraft.util.Unit.CODEC)
                .networkSynchronized(StreamCodec.unit(net.minecraft.util.Unit.INSTANCE)).build());
    }

    static Item part(String name) {
        return Registry.register(BuiltInRegistries.ITEM, Identifier.fromNamespaceAndPath(ID, name), new Item(properties(name)));
    }

    @Override
    public void onInitialize() {
        FletchingConfig.load();
        PayloadTypeRegistry.clientboundPlay().register(FletchingConfig.Sync.TYPE, FletchingConfig.Sync.CODEC);
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
            ServerPlayNetworking.send(handler.player, new FletchingConfig.Sync(FletchingConfig.local().gameplay)));
        Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, Identifier.fromNamespaceAndPath(ID, "master_specialty"), MasterSpecialtyCondition.MAP_CODEC);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Identifier.fromNamespaceAndPath(ID, "sew_quiver"), SewQuiverRecipe.SERIALIZER);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Identifier.fromNamespaceAndPath(ID, "dye_quiver"), QuiverDyeRecipe.SERIALIZER);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Identifier.fromNamespaceAndPath(ID, "upgrade_quiver"),
            QuiverUpgradeRecipe.SERIALIZER);
        CrossbowPayload.register();
        BlueprintShelf.initialize();
        ArrowGrindstone.initialize();
        EmbeddedArrows.initialize();
        MobArrows.initialize();
        BlazeEmbers.initialize();
        RedstonePulse.initialize();
        ServerLivingEntityEvents.AFTER_DAMAGE.register(PiercingArrows::afterDamage);
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, CREATIVE_TAB, FabricCreativeModeTab.builder()
            .title(Component.translatable("itemGroup.meow_fletching.fletching"))
            .icon(() -> new ItemStack(QUIVER))
            .displayItems((parameters, entries) -> {
                entries.accept(Items.FLETCHING_TABLE);
                entries.accept(STORAGE_PLAN);
                entries.accept(INLAY_PLAN);
                entries.accept(QUIVER_PLAN);
                entries.accept(QUIVER);
                entries.accept(COPPER_QUIVER);
                entries.accept(GOLD_QUIVER);
                entries.accept(EMERALD_QUIVER);
                entries.accept(ECHO_QUIVER);
                entries.accept(ANCIENT_QUIVER_CLASP);
                entries.accept(FLETCHING);
                entries.accept(BOOSTED_FLETCHING);
                entries.accept(WIND_FEATHER);
                entries.accept(CURRENT_FLETCHING);
                for (var vane : FlightVane.DIMENSIONAL) {
                    entries.accept(vane.feather());
                    entries.accept(vane.vane());
                }
                for (var material : HeadMaterial.values())
                    for (var shape : HeadShape.values()) entries.accept(material.point(shape));
                entries.accept(BARBED_PATTERN);
                entries.accept(PIERCING_PATTERN);
                entries.accept(EMBER_PATTERN);
                entries.accept(RIFT_PATTERN);
                entries.accept(CROSSWIND_PATTERN);
                entries.accept(PULSE_PATTERN);
            }).build());
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, ARROWS_TAB, FabricCreativeModeTab.builder()
            .title(Component.translatable("itemGroup.meow_fletching.arrows"))
            .icon(() -> new ItemStack(Items.ARROW))
            .displayItems((parameters, entries) -> {
                for (var parts : ArrowParts.values()) {
                    var arrow = new ItemStack(parts.item);
                    entries.accept(arrow);
                    var upgrade = ShaftUpgrade.forMaterial(arrow);
                    if (upgrade != null) entries.accept(upgrade.upgrade(arrow).result());
                }
            }).build());
        // Arrow items register when ArrowParts loads; load it now, before the registries freeze.
        ArrowParts.values();
        PayloadTypeRegistry.serverboundPlay().register(QuiverPriority.Update.TYPE, QuiverPriority.Update.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(QuiverPriority.Update.TYPE, (packet, context) ->
            context.player().setAttached(QuiverPriority.PREFERENCE, packet.priority()));
        PayloadTypeRegistry.serverboundPlay().register(CycleQuiverPayload.TYPE, StreamCodec.unit(CycleQuiverPayload.INSTANCE));
        ServerPlayNetworking.registerGlobalReceiver(CycleQuiverPayload.TYPE, (packet, context) -> Quiver.cycle(context.player()));
        PayloadTypeRegistry.serverboundPlay().register(CycleQuiverSlotPayload.TYPE, CycleQuiverSlotPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(CycleQuiverSlotPayload.TYPE, (packet, context) -> packet.apply(context.player()));
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            Item pattern = null;
            if (key.equals(BuiltInLootTables.NETHER_BRIDGE)) pattern = EMBER_PATTERN;
            else if (key.equals(BuiltInLootTables.END_CITY_TREASURE)) pattern = RIFT_PATTERN;
            else if (key.equals(BuiltInLootTables.TRIAL_CHAMBERS_ENTRANCE)) pattern = CROSSWIND_PATTERN;
            if (pattern != null) {
                table.withPool(LootPool.lootPool().when(LootItemRandomChanceCondition.randomChance(0.30f))
                    .add(LootItem.lootTableItem(pattern)));
            }
            Item modded = StructureLoot.pattern(key.identifier().toString());
            if (modded != null) {
                table.withPool(LootPool.lootPool().when(LootItemRandomChanceCondition.randomChance(0.30f))
                    .add(LootItem.lootTableItem(modded)));
            }
            if (key.equals(BuiltInLootTables.PILLAGER_OUTPOST)) {
                table.withPool(LootPool.lootPool().when(LootItemRandomChanceCondition.randomChance(0.35f))
                    .add(LootItem.lootTableItem(PIERCING_PATTERN)));
            }
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(entries ->
            entries.insertAfter(Items.ARROW, WOODEN, FEATHERED, FLINT, UNFLETCHED_PIERCING, UNFLETCHED_BARBED, PIERCING, BARBED, QUIVER));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(entries ->
            entries.insertAfter(Items.FLINT, FLINT_POINT, PIERCING_POINT, BARBED_POINT, FLETCHING));
    }
}
