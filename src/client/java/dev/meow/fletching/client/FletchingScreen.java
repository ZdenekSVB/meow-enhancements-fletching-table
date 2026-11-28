package dev.meow.fletching.client;

import dev.meow.fletching.FletchingMenu;
import dev.meow.fletching.MeowFletching;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
    private final Button[] layouts = new Button[Quiver.POCKETS];
    private final Button[] tabs = new Button[2];
    private ItemContainerContents shownContents;
    private int shownSlots;
    private final Tooltip unloadTip = Tooltip.create(label("quiver.unload"));

    public FletchingScreen(FletchingMenu handler, Inventory inventory, Component title) {
        super(handler, inventory, title, 176, 184);
        inventoryLabelY = 90;
    }

    private static Component label(String name) { return Component.translatable("meow_fletching." + name); }

    @Override
    protected void init() {
        super.init();
        Component ammo = label("tab.ammo"), quiver = label("tab.quiver");
        int desired = 28 + Math.max(font.width(ammo), font.width(quiver));
        int tabWidth = Math.min(desired, Math.max(20, width - imageWidth - 4));
        leftPos = Math.min(width - imageWidth, Math.max(tabWidth, (width - imageWidth + tabWidth) / 2));
        addTab(4, tabWidth, ammo, new ItemStack(Items.BOW), FletchingMenu.ARROWS_TAB);
        addTab(33, tabWidth, quiver, new ItemStack(MeowFletching.QUIVER), FletchingMenu.QUIVERS_TAB);
        for (int i = 0; i < layouts.length; i++) {
            int count = i + 1, id = FletchingMenu.FIRST_LAYOUT + i;
            var text = Component.literal(count + " × " + Quiver.capacity(count));
            layouts[i] = addRenderableWidget(new Button(leftPos + 8 + 40 * i, topPos + 62, 39, 17,
                text, button -> select(id), supplier -> supplier.get()) {
                @Override
                protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
                    boolean selected = Quiver.slots(menu.quiver()) == count;
                    int x = getX(), y = getY();
                    int edge = selected ? 0xFF785225 : active ? 0xFF88785C : 0xFFABA18F;
                    int fill = selected ? 0xFFF2D7A1 : active && isHoveredOrFocused() ? 0xFFE2D7BF : 0xFFCDC3AD;
                    g.fill(x, y, x + width, y + height, edge);
                    g.fill(x + 1, y + 1, x + width - 1, y + height - (selected ? 3 : 1), fill);
                    g.text(font, getMessage(), x + (width - font.width(getMessage())) / 2, y + 4,
                        active || selected ? 0xFF382D20 : 0xFF776F61, false);
                    if (isFocused()) g.outline(x + 1, y + 1, width - 2, height - 2, 0xFF705632);
                }
            });
        }
        shownSlots = 0;
        updateLayoutButtons();
    }

    private void addTab(int yOffset, int tabWidth, Component name, ItemStack icon, int id) {
        tabs[id] = addRenderableWidget(new Button(leftPos - tabWidth, topPos + yOffset, tabWidth, 27, name,
            button -> select(id), supplier -> supplier.get()) {
            @Override
            protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
                boolean selected = menu.quiversTab() == (id == FletchingMenu.QUIVERS_TAB);
                int x = getX() + (selected ? 0 : 2), y = getY(), right = leftPos + (selected ? 3 : 0);
                int paper = selected ? 0xFFD7CCB5 : isHoveredOrFocused() ? 0xFFCCBFA5 : 0xFFB4A88F;
                g.fill(x + 3, y, right, y + height, 0xFF4D4438);
                g.fill(x + 1, y + 2, right, y + height - 2, 0xFF4D4438);
                g.fill(x, y + 4, right, y + height - 4, 0xFF4D4438);
                g.fill(x + 3, y + 1, right, y + height - 2, paper);
                g.fill(x + 1, y + 4, right, y + height - 4, paper);
                g.fill(x + 4, y + 1, right, y + 2, selected ? 0xFFF8F2DF : 0xFFD7CCB5);
                g.fakeItem(icon, x + 4, y + 5);
                if (tabWidth >= 27) g.text(font, getMessage(), x + 23, y + 9, 0xFF372F26, false);
                if (isFocused()) g.outline(x + 3, y + 3, right - x - 5, height - 6, 0xFF705632);
            }
        });
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int panelX, int panelY) {
        for (Button tab : tabs) if (tab != null && tab.isMouseOver(mouseX, mouseY)) return false;
        return super.hasClickedOutside(mouseX, mouseY, panelX, panelY);
    }

    private void select(int id) {
        if (minecraft.gameMode != null && menu.clickMenuButton(minecraft.player, id)) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
            updateLayoutButtons();
        }
    }

    private void updateLayoutButtons() {
        boolean visible = menu.quiversTab() && Quiver.isQuiver(menu.quiver());
        for (Button button : layouts) button.visible = visible;
        if (!visible) return;
        int count = Quiver.slots(menu.quiver());
        var contents = menu.quiver().get(DataComponents.CONTAINER);
        if (shownSlots == count && shownContents == contents) return;
        shownSlots = count;
        shownContents = contents;
        for (int i = 0; i < layouts.length; i++) {
            boolean current = count == i + 1;
            boolean fits = current || Quiver.repack(menu.quiver(), i + 1) != null;
            layouts[i].active = !current && fits;
            layouts[i].setTooltip(fits ? null : unloadTip);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateLayoutButtons();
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
        graphics.fill(x + 8, y + 20, right - 8, y + 21, 0xFF9F9179);
        if (menu.quiversTab() && !Quiver.isQuiver(menu.quiver())) {
            graphics.text(font, label("quiver.insert"), x + 42, y + 41, 0xFF554936, false);
            return;
        }
        if (menu.quiversTab() && Quiver.slots(menu.quiver()) > 1) {
            Slot selected = menu.getSlot(FletchingMenu.FIRST_POCKET + Quiver.selection(menu.quiver()));
            graphics.fill(x + selected.x, y + selected.y + 18, x + selected.x + 16, y + selected.y + 20, 0xFF705632);
        }
        int arrowX = x + (menu.quiversTab() ? 42 : 108);
        graphics.fill(arrowX, y + 44, arrowX + 19, y + 47, 0xFF756444);
        for (int i = 0; i < 5; i++) graphics.fill(arrowX + 16 + i, y + 40 + i, arrowX + 17 + i, y + 51 - i, 0xFF756444);
    }
}
