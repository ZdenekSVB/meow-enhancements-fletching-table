package dev.meow.fletching.client;

import com.mojang.logging.LogUtils;
import dev.meow.fletching.QuiverPriority;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;

final class QuiverSettings {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("meow-fletching.properties");
    private static QuiverPriority priority = QuiverPriority.HOTBAR;
    static QuiverPriority priority() { return priority; }

    static void initialize() {
        if (Files.isRegularFile(FILE)) {
            try (var reader = Files.newBufferedReader(FILE)) {
                var settings = new Properties();
                settings.load(reader);
                priority = QuiverPriority.CODEC.byName(settings.getProperty("quiverPriority", ""), QuiverPriority.HOTBAR);
            } catch (IOException | IllegalArgumentException e) {
                LogUtils.getLogger().warn("Could not read quiver settings", e);
            }
        }
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> sync());
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof OptionsScreen)) return;
            var label = Component.translatable("meow_fletching.settings.open");
            int buttonWidth = client.font.width(label) + 16;
            Screens.getWidgets(screen).add(Button.builder(label, b -> client.gui.setScreen(new QuiverSettingsScreen(screen)))
                .bounds(width - buttonWidth - 6, 5, buttonWidth, 20).build());
        });
    }

    static void select(QuiverPriority selected) {
        if (priority == selected) return;
        priority = selected;
        try {
            Path temp = Files.createTempFile(FILE.getParent(), "meow-fletching-", ".tmp");
            try {
                Files.writeString(temp, "quiverPriority=" + selected.getSerializedName() + System.lineSeparator());
                Files.move(temp, FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException e) {
            LogUtils.getLogger().warn("Could not save quiver settings", e);
        }
        sync();
    }

    private static void sync() {
        if (ClientPlayNetworking.canSend(QuiverPriority.Update.TYPE))
            ClientPlayNetworking.send(new QuiverPriority.Update(priority));
    }
}
