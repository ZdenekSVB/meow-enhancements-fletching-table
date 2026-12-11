package dev.meow.fletching.client;

import dev.meow.fletching.FletchingConfig;
import dev.meow.fletching.QuiverPriority;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Cloth Config screen, opened from Mod Menu or from the button in Options. */
public final class FletchingConfigScreen {
    private FletchingConfigScreen() {}

    private static Component text(String key) {
        return Component.translatable("meow_fletching.config." + key);
    }

    public static Screen create(Screen parent) {
        var config = FletchingConfig.local();
        var client = config.client;
        var game = config.gameplay;
        var defaults = new FletchingConfig();
        var builder = ConfigBuilder.create().setParentScreen(parent).setTitle(text("title"))
            .setSavingRunnable(FletchingConfigScreen::saved);
        ConfigEntryBuilder entries = builder.entryBuilder();

        ConfigCategory own = builder.getOrCreateCategory(text("client"));
        own.addEntry(entries.startEnumSelector(text("quiver_priority"), QuiverPriority.class, client.quiverPriority)
            .setDefaultValue(defaults.client.quiverPriority)
            .setEnumNameProvider(p -> Component.translatable("meow_fletching.priority." + ((QuiverPriority) p).getSerializedName()))
            .setTooltip(Component.translatable("meow_fletching.settings.hint"))
            .setSaveConsumer(value -> client.quiverPriority = value).build());
        own.addEntry(entries.startBooleanToggle(text("arrow_details_with_shift"), client.arrowDetailsWithShift)
            .setDefaultValue(defaults.client.arrowDetailsWithShift).setTooltip(text("arrow_details_with_shift.tip"))
            .setSaveConsumer(value -> client.arrowDetailsWithShift = value).build());
        own.addEntry(entries.startBooleanToggle(text("vane_particles"), client.vaneParticles)
            .setDefaultValue(defaults.client.vaneParticles).setTooltip(text("vane_particles.tip"))
            .setSaveConsumer(value -> client.vaneParticles = value).build());

        var g = defaults.gameplay;
        ConfigCategory play = builder.getOrCreateCategory(text("gameplay"));
        play.addEntry(entries.startTextDescription(text("gameplay.note")).build());
        play.addEntry(entries.startIntSlider(text("vane_speed_bonus"), game.vaneSpeedBonus, 0, 100)
            .setDefaultValue(g.vaneSpeedBonus).setTextGetter(v -> Component.literal("+" + v + " %"))
            .setTooltip(text("vane_speed_bonus.tip")).setSaveConsumer(v -> game.vaneSpeedBonus = v).build());
        play.addEntry(entries.startIntSlider(text("phantom_drop"), game.phantomDropReduction, 0, 90)
            .setDefaultValue(g.phantomDropReduction).setTextGetter(v -> Component.literal("−" + v + " %"))
            .setSaveConsumer(v -> game.phantomDropReduction = v).build());
        play.addEntry(entries.startIntSlider(text("shulker_range"), game.shulkerRange, 2, 16)
            .setDefaultValue(g.shulkerRange).setTextGetter(v -> Component.translatable("meow_fletching.config.blocks", v))
            .setSaveConsumer(v -> game.shulkerRange = v).build());
        play.addEntry(entries.startIntSlider(text("shulker_turn"), game.shulkerTurn, 1, 50)
            .setDefaultValue(g.shulkerTurn).setTextGetter(v -> Component.literal(v + " %"))
            .setTooltip(text("shulker_turn.tip")).setSaveConsumer(v -> game.shulkerTurn = v).build());
        play.addEntry(entries.startIntSlider(text("feather_salvage"), game.featherSalvage, 0, 100)
            .setDefaultValue(g.featherSalvage).setTextGetter(v -> Component.literal(v + " %"))
            .setTooltip(text("feather_salvage.tip")).setSaveConsumer(v -> game.featherSalvage = v).build());
        play.addEntry(entries.startIntSlider(text("wind_feather_salvage"), game.windFeatherSalvage, 0, 100)
            .setDefaultValue(g.windFeatherSalvage).setTextGetter(v -> Component.literal(v + " %"))
            .setSaveConsumer(v -> game.windFeatherSalvage = v).build());

        ConfigCategory vanes = builder.getOrCreateCategory(text("vanes"));
        vanes.addEntry(entries.startTextDescription(text("vanes.note")).build());
        vanes.addEntry(entries.startBooleanToggle(item("blaze_vane"), game.blazeVane).setDefaultValue(true)
            .setSaveConsumer(v -> game.blazeVane = v).build());
        vanes.addEntry(entries.startBooleanToggle(item("magma_vane"), game.magmaVane).setDefaultValue(true)
            .setSaveConsumer(v -> game.magmaVane = v).build());
        vanes.addEntry(entries.startBooleanToggle(item("chorus_vane"), game.chorusVane).setDefaultValue(true)
            .setSaveConsumer(v -> game.chorusVane = v).build());
        vanes.addEntry(entries.startBooleanToggle(item("phantom_vane"), game.phantomVane).setDefaultValue(true)
            .setSaveConsumer(v -> game.phantomVane = v).build());
        vanes.addEntry(entries.startBooleanToggle(item("shulker_vane"), game.shulkerVane).setDefaultValue(true)
            .setSaveConsumer(v -> game.shulkerVane = v).build());
        return builder.build();
    }

    private static Component item(String name) {
        return Component.translatable("item.meow_fletching." + name);
    }

    private static void saved() {
        FletchingConfig.save();
        QuiverSettings.sync();
        // In singleplayer and LAN this game hosts the world, so its gameplay values apply to everyone in it.
        var server = Minecraft.getInstance().getSingleplayerServer();
        if (server != null) {
            var values = FletchingConfig.local().gameplay;
            server.execute(() -> server.getPlayerList().getPlayers().forEach(player ->
                ServerPlayNetworking.send(player, new FletchingConfig.Sync(values))));
        }
    }
}
