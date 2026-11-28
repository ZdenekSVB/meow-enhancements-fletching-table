package dev.meow.fletching.client;

import dev.meow.fletching.FletchingBatch;
import dev.meow.fletching.FletchingMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.network.chat.Component;

public final class FletchingScreen extends AbstractContainerScreen<FletchingMenu> {
    private static final String[] TABLE_SLOTS = {"base", "tip", "feather", "output"};
    private Button craft;

    public FletchingScreen(FletchingMenu handler, Inventory inventory, Component title) {
        super(handler, inventory, title, 176, 184);
        inventoryLabelY = 90;
    }

    @Override
    protected void init() {
        super.init();
        craft = addRenderableWidget(Button.builder(Component.translatable("meow_fletching.work"), button -> {
            if (minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
            }
        }).bounds(leftPos + 8, topPos + 62, 160, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        FletchingBatch batch = menu.recipe();
        craft.active = menu.hasOutputSpace(batch);
        craft.setMessage(batch == null ? Component.translatable("meow_fletching.work")
            : Component.translatable("meow_fletching.make", batch.count(), batch.result().getHoverName()));
        super.extractRenderState(graphics, mouseX, mouseY, delta);

        if (hoveredSlot != null && hoveredSlot.index < TABLE_SLOTS.length && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()) {
            graphics.setTooltipForNextFrame(font, Component.translatable("meow_fletching.slot." + TABLE_SLOTS[hoveredSlot.index]), mouseX, mouseY);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractBackground(graphics, mouseX, mouseY, delta);
        int x = leftPos, y = topPos;
        int right = x + imageWidth, bottom = y + imageHeight;
        graphics.fill(x, y, right, bottom, 0xFF252021);
        graphics.fill(x + 1, y + 1, right - 2, bottom - 2, 0xFFF8F2DF);
        graphics.fill(x + 3, y + 3, right - 3, bottom - 3, 0xFFD7CCB5);
        graphics.fill(x + 8, y + 20, right - 8, y + 21, 0xFF9F9179);
        for (Slot slot : menu.slots) {
            int left = x + slot.x, top = y + slot.y;
            graphics.fill(left - 1, top - 1, left + 17, top + 17, 0xFF736A5C);
            graphics.fill(left, top, left + 17, top + 17, 0xFFF6EFDD);
            boolean tableSlot = slot.index < TABLE_SLOTS.length;
            int fill = tableSlot && slot.hasItem() ? 0xFFC4B9A5 : 0xFFA89F8F;
            graphics.fill(left, top, left + 16, top + 16, fill);
            if (tableSlot) {
                Component label = Component.translatable("meow_fletching.label." + TABLE_SLOTS[slot.index]);
                graphics.text(font, label, left + 8 - font.width(label) / 2, top - 12, 0xFF483E32, false);
            }
        }
        graphics.fill(x + 108, y + 45, x + 127, y + 48, 0xFF756444);
        for (int i = 0; i < 5; i++) {
            graphics.fill(x + 124 + i, y + 41 + i, x + 125 + i, y + 52 - i, 0xFF756444);
        }
    }
}
