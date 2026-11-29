package dev.meow.fletching.client;

import dev.meow.fletching.PocketOrder;
import dev.meow.fletching.Quiver;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

public record QuiverPreview(Quiver.Preview contents) implements ClientTooltipComponent {
    private static final int CELL = InventorySlotSprite.POCKET_SIZE;

    static MutableComponent selectionMode(PocketOrder mode) {
        if (mode == PocketOrder.MANUAL) return Component.translatable("meow_fletching.quiver.order.manual_info");
        return Component.translatable("meow_fletching.quiver.order.automatic",
            Component.translatable("meow_fletching.quiver.order." + mode.getSerializedName()));
    }

    @Override public int getWidth(Font font) { return contents.pockets().size() * CELL; }
    @Override public int getHeight(Font font) { return CELL + 4; }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor g) {
        draw(g, font, x, y + 2);
    }

    public void draw(GuiGraphicsExtractor g, Font font, int x, int y) {
        for (int i = 0; i < contents.pockets().size(); i++) {
            int left = x + i * CELL;
            InventorySlotSprite.drawPocket(g, left, y, i == contents.selected());
            var stack = contents.pockets().get(i);
            if (!stack.isEmpty()) {
                int itemX = left + InventorySlotSprite.ITEM_INSET;
                int itemY = y + InventorySlotSprite.ITEM_INSET;
                g.fakeItem(stack, itemX, itemY);
                g.itemDecorations(font, stack, itemX, itemY);
            }
            if (i != contents.selected()) InventorySlotSprite.shadePocket(g, left, y);
        }
    }
}
