package dev.meow.fletching.client;

import dev.meow.fletching.FletchingMenu;
import dev.meow.fletching.HeadShape;
import dev.meow.fletching.MeowFletching;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import dev.meow.fletching.Quiver;
import dev.meow.fletching.PocketOrder;
import java.util.function.BooleanSupplier;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.item.Item;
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
    private static final Identifier BENCH = sprite("bench"), TOOLS = sprite("bench_tools");
    private static final Identifier[] GHOSTS = {sprite("tip"), sprite("shaft"), sprite("feather")};
    private static final Item[] STATIONS = {Items.ARROW, MeowFletching.QUIVER, Items.AMETHYST_SHARD, MeowFletching.FLINT_POINT, MeowFletching.PIERCING_PATTERN};
    private static final int[] PAGES = {FletchingMenu.ARROWS_TAB, FletchingMenu.QUIVERS_TAB, FletchingMenu.INLAYS_TAB, FletchingMenu.PARTS_TAB, FletchingMenu.BLUEPRINTS_TAB};
    private static final String[] NAMES = {"ammo", "quiver", "inlays", "parts", "blueprints"};

    private static Identifier sprite(String path) {
        return Identifier.fromNamespaceAndPath(MeowFletching.ID, "container/fletching/" + path);
    }
    private final Button[] layouts = new Button[Quiver.LAYOUTS.size()];
    private final Button[] tabs = new Button[PAGES.length];
    private final Button[] orders = new Button[PocketOrder.values().length];
    private final Button[] heads = new Button[HeadShape.values().length];
    private ItemContainerContents shownContents;
    private int shownSlots;
    private int shownCapacity;
    private final Tooltip unloadTip = Tooltip.create(label("quiver.unload"));

    public FletchingScreen(FletchingMenu handler, Inventory inventory, Component title) {
        super(handler, inventory, title, 176, 184);
        inventoryLabelY = 90;
    }

    private static Component label(String name) { return Component.translatable("meow_fletching." + name); }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < PAGES.length; i++) addTab(i);
        for (int i = 0; i < layouts.length; i++) {
            int count = Quiver.LAYOUTS.get(i);
            int id = FletchingMenu.FIRST_LAYOUT + count - 1;
            var text = Component.literal(count + " × " + (Quiver.totalCapacity(menu.quiver()) / count));
            layouts[i] = addTableButton(8 + 54 * i, 48, 52, text, button -> select(id),
                () -> Quiver.slots(menu.quiver()) == count);
        }
        addOrderChoices();
        for (HeadShape shape : HeadShape.values()) addHeadChoice(shape);
        shownSlots = 0;
        updateLayoutButtons();
    }

    private Button addTableButton(int xOffset, int yOffset, int buttonWidth, Component label,
                                  Button.OnPress action, BooleanSupplier isSelected) {
        return addRenderableWidget(new Button(leftPos + xOffset, topPos + yOffset, buttonWidth, 16,
            label, action, supplier -> supplier.get()) {
            @Override
            protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
                boolean selected = isSelected.getAsBoolean();
                int x = getX(), y = getY();
                int edge = selected ? 0xFF57412C : 0xFF785D45;
                int fill = selected ? 0xFF775136 : active && isHoveredOrFocused() ? 0xFFE4CC9E : 0xFFCFB68E;
                g.fill(x + 1, y, x + width - 1, y + height, edge);
                g.fill(x, y + 1, x + width, y + height - 1, edge);
                g.fill(x + 2, y + 1, x + width - 2, y + height - 2, fill);
                g.fill(x + 3, y + 2, x + width - 3, y + 3, selected ? 0xFFA77F50 : 0xFFF4DDB4);
                if (selected) {
                    g.fill(x + 2, y + 4, x + 4, y + height - 4, 0xFFF1CF84);
                    g.fill(x + width - 4, y + 4, x + width - 2, y + height - 4, 0xFFF1CF84);
                }
                int textWidth = font.width(getMessage());
                float scale = Math.min(1f, (width - 4f) / Math.max(1, textWidth));
                var pose = g.pose();
                pose.pushMatrix();
                pose.translate(x + width / 2f, y + (height - font.lineHeight * scale) / 2f);
                pose.scale(scale);
                g.text(font, getMessage(), -textWidth / 2, 0, selected ? 0xFFFFF2CE : active ? 0xFF382D20 : 0xFF776F61, false);
                pose.popMatrix();
                if (isFocused()) g.outline(x + 1, y + 1, width - 2, height - 2, 0xFF705632);
            }
        });
    }

    private void addOrderChoices() {
        var modes = PocketOrder.values();
        for (PocketOrder mode : modes) {
            String key = "quiver.order." + mode.getSerializedName();
            var choice = addTableButton(8 + 54 * mode.ordinal(), 73, 52, label(key),
                b -> select(FletchingMenu.FIRST_ORDER + mode.ordinal()), () -> Quiver.order(menu.quiver()) == mode);
            choice.setTooltip(Tooltip.create(label(key + ".hint")));
            orders[mode.ordinal()] = choice;
        }
    }

    private void addHeadChoice(HeadShape shape) {
        var stack = new ItemStack(shape.point());
        var button = new Button(leftPos + 8 + 23 * shape.ordinal(), topPos + 68, 21, 18, stack.getHoverName(),
            b -> select(FletchingMenu.FIRST_SHAPE + shape.ordinal()), narration -> narration.get()) {
            @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
                int x = getX(), y = getY();
                boolean selected = menu.selectedShape() == shape;
                g.fill(x, y, x + width, y + height, selected ? 0xFF704B2E : 0xFF9F9179);
                g.fill(x + 1, y + 1, x + width - 1, y + height - (selected ? 3 : 1),
                    selected ? 0xFFF2D7A1 : isHoveredOrFocused() ? 0xFFE9DFC9 : 0xFFCDC3AD);
                var material = menu.headMaterial();
                g.fakeItem(material == null ? stack : new ItemStack(material.point(shape)), x + 2, y + 1);
                if (!active) {
                    g.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0x889B917E);
                    g.outline(x + 13, y + 9, 5, 6, 0xFF493628);
                    g.fill(x + 12, y + 12, x + 19, y + 17, 0xFF614B37);
                    g.fill(x + 15, y + 13, x + 16, y + 15, 0xFFECD6A4);
                }
                if (isFocused()) g.outline(x + 1, y + 1, width - 2, height - 2, 0xFF705632);
            }
        };
        button.setTooltip(Tooltip.create(button.getMessage()));
        heads[shape.ordinal()] = addRenderableWidget(button);
    }

    private void addTab(int index) {
        var name = label("tab." + NAMES[index]);
        var icon = STATIONS[index].getDefaultInstance();
        boolean drawer = index >= 3;
        int available = Math.max(0, leftPos);
        boolean inside = !drawer && available < 21;
        int w = drawer || inside ? 18 : Math.min(68, available);
        boolean named = !drawer && !inside && w >= 53;
        int x = drawer ? imageWidth - 5 - (5 - index) * 20 : inside ? 5 + 20 * index : -w;
        int y = drawer || inside ? 3 : 5 + index * 23;
        tabs[index] = addRenderableWidget(new Button(leftPos + x, topPos + y, w, drawer || inside ? 16 : 21,
            name, b -> select(PAGES[index]), narration -> narration.get()) {
            @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
                int x = getX(), y = getY();
                boolean selected = menu.activeTab() == PAGES[index];
                int fill = selected ? 0xFFEDDBB5 : isHoveredOrFocused() ? 0xFFDECDA9 : 0xFFBBAC8D;
                g.fill(x + 1, y, x + width - 1, y + height, 0xFF65533C);
                g.fill(x, y + 1, x + width, y + height - 1, 0xFF65533C);
                g.fill(x + 1, y + 1, x + width - 1, y + height - 2, fill);
                g.fakeItem(icon, x + (named ? 3 : (width - 16) / 2), y + (height - 16) / 2);
                if (named) g.text(font, name, x + 22, y + 6, 0xFF443322, false);
                if (selected) g.fill(x + 2, y + height - 2, x + width - 2, y + height - 1, 0xFFA47137);
            }
        });
        if (!named) tabs[index].setTooltip(Tooltip.create(name));
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int panelX, int panelY) {
        for (Button tab : tabs) if (tab != null && tab.isMouseOver(mouseX, mouseY)) return false;
        return super.hasClickedOutside(mouseX, mouseY, panelX, panelY);
    }

    private void select(int id) {
        sendPage(id);
        updateLayoutButtons();
    }

    private void sendPage(int id) {
        if (minecraft.gameMode != null && menu.clickMenuButton(minecraft.player, id))
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    private void updateLayoutButtons() {
        int visibleTabs = 0;
        for (int i = 0; i < tabs.length; i++) {
            tabs[i].visible = menu.pageAvailable(PAGES[i]);
            if (i < 3 && tabs[i].visible && leftPos >= 21) tabs[i].setY(topPos + 5 + visibleTabs++ * 23);
        }
        for (HeadShape shape : HeadShape.values()) {
            var button = heads[shape.ordinal()];
            boolean known = menu.supports(shape);
            var material = menu.headMaterial();
            var name = new ItemStack(material == null ? shape.point() : material.point(shape)).getHoverName();
            if (button.active != known || !name.equals(button.getMessage())) {
                button.setMessage(name);
                button.active = known;
                button.setTooltip(Tooltip.create(known ? button.getMessage() : label("pattern.hint." + shape.name().toLowerCase(java.util.Locale.ROOT))));
            }
            button.visible = menu.shapingHead();
        }
        boolean visible = menu.quiversTab() && Quiver.isQuiver(menu.quiver());
        var choices = Quiver.layouts(menu.quiver());
        for (int i = 0; i < layouts.length; i++) layouts[i].visible = visible && i < choices.size();
        for (Button choice : orders) choice.visible = visible && Quiver.slots(menu.quiver()) > 1;
        if (!visible) return;
        int count = Quiver.slots(menu.quiver());
        var contents = menu.quiver().get(DataComponents.CONTAINER);
        int capacity = Quiver.totalCapacity(menu.quiver());
        if (shownSlots == count && shownContents == contents && shownCapacity == capacity) return;
        shownCapacity = capacity;
        shownSlots = count;
        shownContents = contents;
        int stride = choices.size() == 4 ? 41 : 54;
        for (int i = 0; i < choices.size(); i++) {
            layouts[i].setX(leftPos + 8 + stride * i);
            layouts[i].setWidth(choices.size() == 4 ? 37 : 52);
            int target = Quiver.LAYOUTS.get(i);
            layouts[i].setMessage(Component.literal(target + " × " + (capacity / target)));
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
        if (hoveredSlot != null && hoveredSlot.isActive() && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()) {
            var choices = WorkbenchGuide.examples(menu, hoveredSlot);
            if (!choices.isEmpty()) {
                graphics.nextStratum();
                WorkbenchGuide.card(graphics, font, hoveredSlot, choices, mouseX, mouseY, width, height);
            }
        }
    }

    private void drawStation(GuiGraphicsExtractor g, int x, int y) {
        int page = menu.activeTab();
        if (page == FletchingMenu.BLUEPRINTS_TAB) {
            for (int row : new int[]{43, 66, 87}) {
                g.fill(x + 8, y + row - 1, x + 167, y + row, 0xFFD8B587);
                g.fill(x + 8, y + row, x + 167, y + row + 2, 0xFF795937);
            }
        } else if (page == FletchingMenu.INLAYS_TAB) {
            g.fill(x + 98, y + 27, x + 168, y + 86, 0xFF7F6445);
            g.fill(x + 97, y + 25, x + 166, y + 84, 0xFFEAD8AC);
            g.fill(x + 101, y + 23, x + 105, y + 28, 0xFF977341);
        } else if (page == FletchingMenu.PARTS_TAB) {
            g.fill(x + 43, y + 42, x + 76, y + 65, 0xFF785C47);
            g.fill(x + 45, y + 43, x + 74, y + 63, 0xFFB09879);
        } else if (page == FletchingMenu.QUIVERS_TAB) {
            g.fill(x + 9, y + 23, x + 37, y + 45, 0xFF70503C);
            g.fill(x + 11, y + 24, x + 35, y + 43, 0xFFB28B60);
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
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BENCH, x + 4, y + 21, 168, 68);
        drawStation(graphics, x, y);
        if (menu.activeTab() == FletchingMenu.ARROWS_TAB && !menu.getSlot(FletchingMenu.OUTPUT).isActive()) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, TOOLS, x + 4, y + 21, 168, 68);
        }
        for (Slot slot : menu.slots) {
            if (!slot.isActive()) continue;
            int left = x + slot.x, top = y + slot.y;
            if (slot.index >= 4 && slot.index < FletchingMenu.HOLDER) {
                InventorySlotSprite.drawInventory(graphics, left, top, false);
                continue;
            }
            boolean over = mouseX >= left && mouseX < left + 16 && mouseY >= top && mouseY < top + 16;
            WorkbenchGuide.mark(graphics, left, top, slot.hasItem(), over);
            int toolIndex = slot.index - FletchingMenu.FIRST_TOOL;
            if (toolIndex >= 0 && toolIndex < dev.meow.fletching.BenchTool.values().length) {
                var tool = dev.meow.fletching.BenchTool.values()[toolIndex];
                if (menu.needsTool(tool) && !menu.toolReady(tool))
                    graphics.fill(left - 1, top + 16, left + 17, top + 18, 0xFF9B472D);
            }
            if (slot.hasItem() || slot.index == FletchingMenu.OUTPUT || slot.index == FletchingMenu.INLAY_OUTPUT) continue;
            if (slot.index < GHOSTS.length) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, GHOSTS[slot.index], left, top, 16, 16);
            } else {
                var choices = WorkbenchGuide.examples(menu, slot);
                if (!choices.isEmpty()) {
                    // A small reference on the wood leaves real, full-size items immediately recognizable.
                    var pose = graphics.pose();
                    pose.pushMatrix();
                    pose.translate(left + 3, top + 3);
                    pose.scale(0.625f);
                    graphics.fakeItem(choices.getFirst().getDefaultInstance(), 0, 0);
                    pose.popMatrix();
                }
            }
        }
        if (menu.activeTab() == FletchingMenu.BLUEPRINTS_TAB) return;
        if (menu.activeTab() == FletchingMenu.INLAYS_TAB) {
            var material = menu.getSlot(FletchingMenu.INLAY_MATERIAL).getItem();
            if (material.isEmpty()) {
                material = menu.getCarried();
                if (material.isEmpty()) {
                    for (var slot : menu.slots) {
                        if (slot.isActive() && mouseX >= x + slot.x && mouseX < x + slot.x + 16
                            && mouseY >= y + slot.y && mouseY < y + slot.y + 16) {
                            material = slot.getItem();
                            break;
                        }
                    }
                }
            }
            graphics.text(font, Component.literal("+"), x + 32, y + 50, 0xFF725332, false);
            graphics.text(font, Component.literal("›"), x + 62, y + 50, 0xFF725332, false);
            int type = FletchingMenu.SUPPLIES.indexOf(material.getItem());
            var note = label(type < 0 ? "note.choose" : "note." + type);
            int yy = y + 28;
            for (var line : font.split(note, 62)) {
                graphics.text(font, line, x + 101, yy, 0xFF51402C, false);
                yy += font.lineHeight;
            }
            int foot = y + 65;
            for (var line : font.split(label("note.batch"), 62)) {
                graphics.text(font, line, x + 101, foot, 0xFF654C31, false);
                foot += font.lineHeight;
            }
            return;
        }
        var upgrade = menu.upgradeOption();
        if (menu.activeTab() == FletchingMenu.ARROWS_TAB && upgrade != null) {
            graphics.text(font, label(upgrade.label), x + 10, y + 66, 0xFF514539, false);
            graphics.text(font, label(menu.supports(upgrade) ? (upgrade.ingredient == Items.REDSTONE ? "upgrade.cost.redstone" : "upgrade.cost") : "upgrade.locked"), x + 10, y + 77, 0xFF5C4C36, false);
        }
        if (menu.quiversTab() && !Quiver.isQuiver(menu.quiver())) {
            graphics.text(font, label("quiver.insert"), x + 42, y + 30, 0xFF554936, false);
            return;
        }
        if (menu.quiversTab()) {
            var preview = new QuiverPreview(Quiver.Preview.of(menu.quiver()));
            if (Quiver.slots(menu.quiver()) == 8) {
                var pose = graphics.pose();
                pose.pushMatrix();
                pose.translate(x + 40, y + 26);
                pose.scale(2f / 3f);
                preview.draw(graphics, font, 0, 0);
                pose.popMatrix();
            } else {
                preview.draw(graphics, font, x + 73, y + 22);
            }
            if (Quiver.slots(menu.quiver()) > 1) {
                var title = label("quiver.order.title");
                graphics.text(font, title, x + 8, y + 66, 0xFF5C4C36, false);
                graphics.fill(x + 12 + font.width(title), y + 70, x + 168, y + 71, 0xFFB6A98F);
            }
        }
        if (menu.quiversTab() && Quiver.slots(menu.quiver()) == 8) return;
        if (menu.activeTab() == FletchingMenu.ARROWS_TAB && !menu.getSlot(FletchingMenu.OUTPUT).isActive()) return;
        int arrowX = x + (menu.quiversTab() ? 42 : 108);
        int arrowY = y + (menu.quiversTab() ? 29 : 49);
        graphics.fill(arrowX, arrowY + 4, arrowX + 19, arrowY + 7, 0xFF756444);
        for (int i = 0; i < 5; i++) graphics.fill(arrowX + 16 + i, arrowY + i, arrowX + 17 + i, arrowY + 11 - i, 0xFF756444);
    }
}
