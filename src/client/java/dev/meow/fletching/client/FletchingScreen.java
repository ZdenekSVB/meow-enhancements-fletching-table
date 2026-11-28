package dev.meow.fletching.client;

import dev.meow.fletching.FletchingBatch;
import dev.meow.fletching.FletchingMenu;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;

public final class FletchingScreen extends HandledScreen<FletchingMenu> {
    private static final String[] TABLE_SLOTS = {"base", "tip", "feather", "output"};
    private ButtonWidget craft;

    public FletchingScreen(FletchingMenu handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundHeight = 184;
        playerInventoryTitleY = 90;
    }

    @Override
    protected void init() {
        super.init();
        craft = addDrawableChild(ButtonWidget.builder(Text.translatable("meow_fletching.work"), button -> {
            if (client != null && client.interactionManager != null) {
                client.interactionManager.clickButton(handler.syncId, 0);
            }
        }).dimensions(x + 8, y + 62, 160, 20).build());
    }

    @Override
    public void render(DrawContext graphics, int mouseX, int mouseY, float delta) {
        FletchingBatch batch = handler.recipe();
        craft.active = handler.hasOutputSpace(batch);
        craft.setMessage(batch == null ? Text.translatable("meow_fletching.work")
            : Text.translatable("meow_fletching.make", batch.count(), batch.result().getName()));
        super.render(graphics, mouseX, mouseY, delta);
        drawMouseoverTooltip(graphics, mouseX, mouseY);
        if (focusedSlot != null && focusedSlot.id < TABLE_SLOTS.length && !focusedSlot.hasStack() && handler.getCursorStack().isEmpty()) {
            graphics.drawTooltip(textRenderer, Text.translatable("meow_fletching.slot." + TABLE_SLOTS[focusedSlot.id]), mouseX, mouseY);
        }
    }

    @Override
    protected void drawBackground(DrawContext graphics, float delta, int mouseX, int mouseY) {
        int right = x + backgroundWidth, bottom = y + backgroundHeight;
        graphics.fill(x, y, right, bottom, 0xFF252021);
        graphics.fill(x + 1, y + 1, right - 2, bottom - 2, 0xFFF8F2DF);
        graphics.fill(x + 3, y + 3, right - 3, bottom - 3, 0xFFD7CCB5);
        graphics.fill(x + 8, y + 20, right - 8, y + 21, 0xFF9F9179);
        for (Slot slot : handler.slots) {
            int left = x + slot.x, top = y + slot.y;
            graphics.fill(left - 1, top - 1, left + 17, top + 17, 0xFF736A5C);
            graphics.fill(left, top, left + 17, top + 17, 0xFFF6EFDD);
            boolean tableSlot = slot.id < TABLE_SLOTS.length;
            int fill = tableSlot && slot.hasStack() ? 0xFFC4B9A5 : 0xFFA89F8F;
            graphics.fill(left, top, left + 16, top + 16, fill);
            if (tableSlot) {
                Text label = Text.translatable("meow_fletching.label." + TABLE_SLOTS[slot.id]);
                graphics.drawText(textRenderer, label, left + 8 - textRenderer.getWidth(label) / 2, top - 12, 0xFF483E32, false);
            }
        }
        graphics.fill(x + 108, y + 45, x + 127, y + 48, 0xFF756444);
        for (int i = 0; i < 5; i++) {
            graphics.fill(x + 124 + i, y + 41 + i, x + 125 + i, y + 52 - i, 0xFF756444);
        }
    }
}
