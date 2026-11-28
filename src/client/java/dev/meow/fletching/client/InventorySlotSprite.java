package dev.meow.fletching.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import dev.meow.fletching.MeowFletching;

final class InventorySlotSprite {
    static final int POCKET_SIZE = 24;
    static final int ITEM_INSET = (POCKET_SIZE - 16) / 2;
    private static final Identifier POCKET = Identifier.fromNamespaceAndPath(MeowFletching.ID, "container/quiver/pocket");
    private static final Identifier SELECTED = Identifier.fromNamespaceAndPath(MeowFletching.ID, "container/quiver/pocket_selected");

    static void drawPocket(GuiGraphicsExtractor g, int left, int top, boolean selected) {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, selected ? SELECTED : POCKET, left, top, POCKET_SIZE, POCKET_SIZE);
    }

    static void shadePocket(GuiGraphicsExtractor g, int left, int top) {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, POCKET, left, top, POCKET_SIZE, POCKET_SIZE, 0x64000000);
    }

    static void drawInventory(GuiGraphicsExtractor g, int x, int y, boolean occupiedWorkSlot) {
        g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF736A5C);
        g.fill(x, y, x + 17, y + 17, 0xFFF6EFDD);
        g.fill(x, y, x + 16, y + 16, occupiedWorkSlot ? 0xFFC4B9A5 : 0xFFA89F8F);
    }
}
