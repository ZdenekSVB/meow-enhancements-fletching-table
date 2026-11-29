package dev.meow.fletching.client;

import dev.meow.fletching.QuiverMenu;
import dev.meow.fletching.PocketOrder;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public final class QuiverScreen extends AbstractContainerScreen<QuiverMenu> {
    public QuiverScreen(QuiverMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 148 + menu.extraHeight());
        inventoryLabelY = 54 + menu.extraHeight();
    }

    @Override
    protected void extractSlot(GuiGraphicsExtractor g, Slot slot, int mouseX, int mouseY) {
        super.extractSlot(g, slot, mouseX, mouseY);
        if (slot.index < menu.pocketCount() && slot.index != menu.selectedPocket()) {
            InventorySlotSprite.shadePocket(g, slot.x - InventorySlotSprite.ITEM_INSET, slot.y - InventorySlotSprite.ITEM_INSET);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractBackground(g, mouseX, mouseY, delta);
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF40302A);
        g.fill(x + 1, y + 1, x + imageWidth - 2, y + imageHeight - 2, 0xFFF8F2DF);
        g.fill(x + 3, y + 3, x + imageWidth - 3, y + imageHeight - 3, 0xFFD7CCB5);
        var mode = menu.pocketOrder();
        if (mode != PocketOrder.MANUAL) {
            g.text(font, QuiverPreview.automaticMode(mode), x + 8, y + 16, 0xFF64533E, false);
        }
        int selected = menu.selectedPocket();
        for (var slot : menu.slots) {
            int left = x + slot.x, top = y + slot.y;
            if (slot.index < menu.pocketCount())
                InventorySlotSprite.drawPocket(g, left - InventorySlotSprite.ITEM_INSET, top - InventorySlotSprite.ITEM_INSET, slot.index == selected);
            else
                InventorySlotSprite.drawInventory(g, left, top, false);
        }
    }
}
