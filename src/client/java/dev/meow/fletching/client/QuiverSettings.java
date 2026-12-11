package dev.meow.fletching.client;

import dev.meow.fletching.FletchingConfig;
import dev.meow.fletching.QuiverPriority;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;

/** Keeps the server informed of the quiver priority and the client's gameplay values in line with the server. */
final class QuiverSettings {
    static QuiverPriority priority() { return FletchingConfig.local().client.quiverPriority; }

    static void initialize() {
        ClientPlayNetworking.registerGlobalReceiver(FletchingConfig.Sync.TYPE, (packet, context) ->
            FletchingConfig.useServerValues(packet.values()));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> sync());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> FletchingConfig.useOwnValues());
        // Players without Mod Menu still reach the settings from Options.
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof OptionsScreen)) return;
            var label = Component.translatable("meow_fletching.settings.open");
            int buttonWidth = client.font.width(label) + 16;
            Screens.getWidgets(screen).add(Button.builder(label, b -> client.gui.setScreen(FletchingConfigScreen.create(screen)))
                .bounds(width - buttonWidth - 6, 5, buttonWidth, 20).build());
        });
    }

    static void sync() {
        if (ClientPlayNetworking.canSend(QuiverPriority.Update.TYPE))
            ClientPlayNetworking.send(new QuiverPriority.Update(priority()));
    }
}
