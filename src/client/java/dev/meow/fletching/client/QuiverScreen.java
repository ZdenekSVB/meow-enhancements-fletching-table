package dev.meow.fletching.client;

import dev.meow.fletching.QuiverMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class QuiverScreen extends AbstractContainerScreen<QuiverMenu> {
    public QuiverScreen(QuiverMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 148);
        inventoryLabelY = 54;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractBackground(g, mouseX, mouseY, delta);
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF40302A);
        g.fill(x + 1, y + 1, x + imageWidth - 2, y + imageHeight - 2, 0xFFF8F2DF);
        g.fill(x + 3, y + 3, x + imageWidth - 3, y + imageHeight - 3, 0xFFD7CCB5);
        int first = x + menu.getSlot(0).x, last = x + menu.getSlot(menu.pocketCount() - 1).x;
        g.fill(first - 5, y + 24, last + 21, y + 50, 0xFF553923);
        int selected = menu.selectedPocket();
        for (var slot : menu.slots) {
            int left = x + slot.x, top = y + slot.y;
            if (slot.index < menu.pocketCount()) {
                g.fill(left - 2, top - 2, left + 18, top + 18, slot.index == selected ? 0xFFFFCE82 : 0xFFA18262);
                g.fill(left, top, left + 16, top + 16, 0xFF564331);
            } else {
                g.fill(left - 1, top - 1, left + 17, top + 17, 0xFF736A5C);
                g.fill(left, top, left + 17, top + 17, 0xFFF6EFDD);
                g.fill(left, top, left + 16, top + 16, 0xFFA89F8F);
            }
        }
    }
}
