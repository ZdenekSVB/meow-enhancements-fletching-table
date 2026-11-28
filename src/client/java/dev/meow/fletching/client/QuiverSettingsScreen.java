package dev.meow.fletching.client;

import dev.meow.fletching.QuiverPriority;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class QuiverSettingsScreen extends Screen {
    private final Screen parent;
    private final Button[] choices = new Button[QuiverPriority.values().length];

    QuiverSettingsScreen(Screen parent) {
        super(Component.translatable("meow_fletching.settings.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int y = Math.max(30, height / 2 - 54);
        for (var priority : QuiverPriority.values()) {
            var text = Component.translatable("meow_fletching.priority." + priority.getSerializedName());
            choices[priority.ordinal()] = addRenderableWidget(Button.builder(text, button -> {
                QuiverSettings.select(priority);
                refresh();
            }).bounds(width / 2 - 100, y, 200, 20).build());
            y += 24;
        }
        refresh();
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
            .bounds(width / 2 - 100, height - 26, 200, 20).build());
    }

    private void refresh() {
        for (var priority : QuiverPriority.values()) choices[priority.ordinal()].active = priority != QuiverSettings.priority();
    }

    @Override public void onClose() { minecraft.gui.setScreen(parent); }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractRenderState(g, mx, my, delta);
        g.centeredText(font, title, width / 2, Math.max(8, height / 2 - 76), 0xFFFFFFFF);
        var text = Component.translatable("meow_fletching.settings.hint");
        int w = Math.min(284, width - 24);
        g.textWithWordWrap(font, text, (width - w) / 2, choices[2].getY() + 27, w, 0xFFDDDDDD);
    }
}
