package dev.meow.fletching.client;

import dev.meow.fletching.FletchingMenu;
import dev.meow.fletching.MeowFletching;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import dev.meow.fletching.Quiver;
import dev.meow.fletching.PocketOrder;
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
    private static final int ICON_TAB_WIDTH = 24;
    private final Button[] layouts = new Button[Quiver.LAYOUTS.size()];
    private final Button[] tabs = new Button[2];
    private Button orderButton;
    private PocketOrder shownOrder;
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
        int tabWidth = desired <= leftPos ? desired : ICON_TAB_WIDTH;
        addTab(4, tabWidth, ammo, new ItemStack(Items.BOW), FletchingMenu.ARROWS_TAB);
        addTab(33, tabWidth, quiver, new ItemStack(MeowFletching.QUIVER), FletchingMenu.QUIVERS_TAB);
        for (int i = 0; i < layouts.length; i++) {
            int count = Quiver.LAYOUTS.get(i);
            int id = FletchingMenu.FIRST_LAYOUT + count - 1;
            var text = Component.literal(count + " × " + Quiver.capacity(count));
            layouts[i] = addRenderableWidget(new Button(leftPos + 8 + 54 * i, topPos + 48, 52, 16,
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
        orderButton = addRenderableWidget(Button.builder(Component.empty(),
            button -> select(FletchingMenu.FIRST_ORDER + Quiver.order(menu.quiver()).next().ordinal()))
            .bounds(leftPos + 8, topPos + 67, 160, 18).build());
        shownOrder = null;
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
                if (tabWidth > ICON_TAB_WIDTH) g.text(font, getMessage(), x + 23, y + 9, 0xFF372F26, false);
                if (isFocused()) g.outline(x + 3, y + 3, right - x - 5, height - 6, 0xFF705632);
            }
        });
        if (tabWidth == ICON_TAB_WIDTH) tabs[id].setTooltip(Tooltip.create(name));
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
        orderButton.visible = visible && Quiver.slots(menu.quiver()) > 1;
        if (!visible) return;
        var order = Quiver.order(menu.quiver());
        if (shownOrder != order) {
            shownOrder = order;
            String key = "quiver.order." + order.getSerializedName();
            orderButton.setMessage(label(key));
            orderButton.setTooltip(Tooltip.create(label(key + ".hint")));
        }
        int count = Quiver.slots(menu.quiver());
        var contents = menu.quiver().get(DataComponents.CONTAINER);
        if (shownSlots == count && shownContents == contents) return;
        shownSlots = count;
        shownContents = contents;
        for (int i = 0; i < layouts.length; i++) {
            int target = Quiver.LAYOUTS.get(i);
            boolean current = count == target;
            boolean fits = current || Quiver.repack(menu.quiver(), target) != null;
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
            graphics.text(font, label("quiver.insert"), x + 42, y + 30, 0xFF554936, false);
            return;
        }
        if (menu.quiversTab()) {
            var preview = new QuiverPreview(Quiver.Preview.of(menu.quiver()));
            preview.draw(graphics, font, x + 73, y + 22);
        }
        int arrowX = x + (menu.quiversTab() ? 42 : 108);
        int arrowY = y + (menu.quiversTab() ? 29 : 40);
        graphics.fill(arrowX, arrowY + 4, arrowX + 19, arrowY + 7, 0xFF756444);
        for (int i = 0; i < 5; i++) graphics.fill(arrowX + 16 + i, arrowY + i, arrowX + 17 + i, arrowY + 11 - i, 0xFF756444);
    }
}
