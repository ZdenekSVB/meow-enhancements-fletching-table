package dev.meow.fletching.client;

import dev.meow.fletching.QuiverMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.client.gui.components.inventory.SlotWidget;

public final class QuiverScreen extends AbstractContainerScreen<QuiverMenu> {
    public QuiverScreen(QuiverMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 148 + menu.extraHeight());
        inventoryLabelY = 54 + menu.extraHeight();
    }

    @Override
    protected void updateSlotWidgets() {
        // Since MC 26.4 every slot is a widget drawn at its place on the screen; unselected pockets get a shade over the item.
        var minecraft = net.minecraft.client.Minecraft.getInstance();
        var tooltips = SlotWidget.defaultTooltip(minecraft);
        var widgets = new java.util.ArrayList<SlotWidget>();
        for (var slot : menu.slots)
            widgets.add(new SlotWidget(slot, minecraft, imageWidth, leftPos, topPos, tooltips) {
                @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
                    super.extractWidgetRenderState(g);
                    if (slot.index < menu.pocketCount() && slot.index != menu.selectedPocket())
                        InventorySlotSprite.shadePocket(g, getX() + 1 - InventorySlotSprite.ITEM_INSET, getY() + 1 - InventorySlotSprite.ITEM_INSET);
                }
            });
        setSlotWidgets(widgets);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF40302A);
        g.fill(x + 1, y + 1, x + imageWidth - 2, y + imageHeight - 2, 0xFFF8F2DF);
        g.fill(x + 3, y + 3, x + imageWidth - 3, y + imageHeight - 3, 0xFFD7CCB5);
        var mode = menu.pocketOrder();
        g.text(font, QuiverPreview.selectionMode(mode), x + 8, y + 16, 0xFF64533E, false);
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
