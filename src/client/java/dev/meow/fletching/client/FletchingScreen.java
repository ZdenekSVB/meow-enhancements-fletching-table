package dev.meow.fletching.client;

import dev.meow.fletching.FletchingBatch;
import dev.meow.fletching.FletchingMenu;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;

public final class FletchingScreen extends HandledScreen<FletchingMenu> {
    private static final Item[] HINTS = {Items.STICK, Items.FLINT, Items.FEATHER};
    private static final String[] SLOT_HINTS = {"base", "tip", "feather"};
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
        if (focusedSlot != null && focusedSlot.id < 3 && !focusedSlot.hasStack() && handler.getCursorStack().isEmpty()) {
            graphics.drawTooltip(textRenderer, Text.translatable("meow_fletching.slot." + SLOT_HINTS[focusedSlot.id]), mouseX, mouseY);
        }
    }

    @Override
    protected void drawBackground(DrawContext graphics, float delta, int mouseX, int mouseY) {
        int right = x + backgroundWidth, bottom = y + backgroundHeight;
        graphics.fill(x, y, right, bottom, 0xFF252021);
        graphics.fill(x + 1, y + 1, right - 2, bottom - 2, 0xFFF8F2DF);
        graphics.fill(x + 3, y + 3, right - 3, bottom - 3, 0xFFD7CCB5);
        graphics.fill(x + 8, y + 22, right - 8, y + 23, 0xFF9F9179);
        for (Slot slot : handler.slots) {
            int left = x + slot.x, top = y + slot.y;
            graphics.fill(left - 1, top - 1, left + 17, top + 17, 0xFF736A5C);
            graphics.fill(left, top, left + 17, top + 17, 0xFFF6EFDD);
            graphics.fill(left, top, left + 16, top + 16, 0xFFA89F8F);
            if (slot.id < 3 && !slot.hasStack()) {
                graphics.drawItem(new ItemStack(HINTS[slot.id]), left, top);
                graphics.fill(left, top, left + 16, top + 16, 0xAAAAA192);
            }
        }
        graphics.fill(x + 106, y + 41, x + 127, y + 44, 0xFF756444);
        for (int i = 0; i < 5; i++) {
            graphics.fill(x + 124 + i, y + 37 + i, x + 125 + i, y + 48 - i, 0xFF756444);
        }
    }
}
