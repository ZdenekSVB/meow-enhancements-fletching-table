package dev.meow.fletching.client;

import dev.meow.fletching.Quiver;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

public record QuiverPreview(Quiver.Preview contents) implements ClientTooltipComponent {
    private static final int CELL = 20;

    @Override public int getWidth(Font font) { return contents.pockets().size() * CELL + 6; }
    @Override public int getHeight(Font font) { return CELL + 8; }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor g) {
        draw(g, font, x, y + 2);
    }

    public void draw(GuiGraphicsExtractor g, Font font, int x, int y) {
        int right = x + getWidth(font), bottom = y + CELL + 5;
        g.fill(x + 1, y, right - 1, bottom, 0xFF553923);
        g.fill(x, y + 1, right, bottom - 1, 0xFF553923);
        for (int i = 0; i < contents.pockets().size(); i++) {
            int left = x + 3 + i * CELL, top = y + 2;
            boolean selected = i == contents.selected();
            g.fill(left, top, left + 19, top + 20, selected ? 0xFFFFCE82 : 0xFFA18262);
            g.fill(left + 1, top + 1, left + 18, top + 18, selected ? 0xFF6B5641 : 0xFF473C33);
            var stack = contents.pockets().get(i);
            if (!stack.isEmpty()) {
                g.fakeItem(stack, left + 1, top + 1);
                g.itemDecorations(font, stack, left + 1, top + 1);
            }
        }
    }
}
