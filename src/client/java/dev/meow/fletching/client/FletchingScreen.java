package dev.meow.fletching.client;

import dev.meow.fletching.FletchingMenu;
import dev.meow.fletching.Quiver;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public final class FletchingScreen extends AbstractContainerScreen<FletchingMenu> {
    private static final String[] TABLE_SLOTS = {"tip", "base", "feather", "output"};
    private Button layout;
    private ItemContainerContents shownContents;
    private int shownSlots;
    private final Tooltip unloadTip = Tooltip.create(label("quiver.unload"));

    public FletchingScreen(FletchingMenu handler, Inventory inventory, Component title) {
        super(handler, inventory, title, 176, 194);
        inventoryLabelY = 100;
    }

    private static Component label(String name) { return Component.translatable("meow_fletching." + name); }

    @Override
    protected void init() {
        super.init();
        addTab(8, "tab.arrows", FletchingMenu.ARROWS_TAB);
        addTab(88, "tab.quivers", FletchingMenu.QUIVERS_TAB);
        layout = addRenderableWidget(Button.builder(Component.empty(), button -> select(
            Quiver.slots(menu.quiver()) == 1 ? FletchingMenu.SET_DIVIDED : FletchingMenu.SET_SINGLE
        )).bounds(leftPos + 14, topPos + 73, 148, 18).build());
        shownSlots = 0;
        updateLayoutButton();
    }

    private void addTab(int x, String name, int id) {
        addRenderableWidget(new Button(leftPos + x, topPos + 20, 80, 17, label(name),
            button -> select(id), supplier -> supplier.get()) {
            @Override
            protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
                boolean selected = menu.quiversTab() == (id == FletchingMenu.QUIVERS_TAB);
                int x = getX(), y = getY();
                g.fill(x, y, x + width, y + height, 0xFF867962);
                g.fill(x + 1, y + 1, x + width - 1, y + height - 1,
                    selected ? 0xFFE9DFC8 : isHoveredOrFocused() ? 0xFFD9CEB6 : 0xFFC5B99E);
                if (selected) g.fill(x + 1, y + height - 2, x + width - 1, y + height, 0xFF705632);
                if (isFocused()) g.outline(x + 1, y + 1, width - 2, height - 2, 0xFFFFFFFF);
                g.text(font, getMessage(), x + (width - font.width(getMessage())) / 2, y + 4, 0xFF372F26, false);
            }
        });
    }

    private void select(int id) {
        if (minecraft.gameMode != null && menu.clickMenuButton(minecraft.player, id)) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
            updateLayoutButton();
        }
    }

    private void updateLayoutButton() {
        layout.visible = menu.quiversTab() && Quiver.isQuiver(menu.quiver());
        if (!layout.visible) return;
        int count = Quiver.slots(menu.quiver());
        var contents = menu.quiver().get(DataComponents.CONTAINER);
        if (shownSlots == count && shownContents == contents) return;
        shownSlots = count;
        shownContents = contents;
        layout.setMessage(label(count == 1 ? "quiver.divide" : "quiver.combine"));
        layout.active = Quiver.repack(menu.quiver()) != null;
        layout.setTooltip(layout.active ? null : unloadTip);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateLayoutButton();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        if (hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()) {
            int i = hoveredSlot.index;
            if (i < TABLE_SLOTS.length || i == FletchingMenu.HOLDER)
                graphics.setTooltipForNextFrame(font, label(i == FletchingMenu.HOLDER ? "quiver.insert" : "slot." + TABLE_SLOTS[i]), mouseX, mouseY);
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
        for (Slot slot : menu.slots) {
            if (!slot.isActive()) continue;
            int left = x + slot.x, top = y + slot.y;
            graphics.fill(left - 1, top - 1, left + 17, top + 17, 0xFF736A5C);
            graphics.fill(left, top, left + 17, top + 17, 0xFFF6EFDD);
            boolean workSlot = slot.index < TABLE_SLOTS.length || slot.index >= FletchingMenu.HOLDER;
            graphics.fill(left, top, left + 16, top + 16, workSlot && slot.hasItem() ? 0xFFC4B9A5 : 0xFFA89F8F);
        }
        if (menu.quiversTab() && !Quiver.isQuiver(menu.quiver())) {
            graphics.text(font, label("quiver.insert"), x + 42, y + 53, 0xFF554936, false);
            return;
        }
        if (menu.quiversTab() && Quiver.slots(menu.quiver()) > 1) {
            Slot selected = menu.getSlot(FletchingMenu.FIRST_POCKET + Quiver.selection(menu.quiver()));
            graphics.fill(x + selected.x, y + selected.y + 18, x + selected.x + 16, y + selected.y + 20, 0xFF705632);
        }
        int arrowX = x + (menu.quiversTab() ? 42 : 108);
        graphics.fill(arrowX, y + 56, arrowX + 19, y + 59, 0xFF756444);
        for (int i = 0; i < 5; i++) graphics.fill(arrowX + 16 + i, y + 52 + i, arrowX + 17 + i, y + 63 - i, 0xFF756444);
    }
}
