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
    private enum Navigation { SIDE, TOP, SPLIT, DESK }
    private static Navigation preferredNavigation = Navigation.SIDE;
    private static boolean cyclingHints;
    private static final Identifier BENCH = sprite("bench"), DESK = sprite("desk"), TOOLS = sprite("bench_tools");
    private static final Identifier[] GHOSTS = {sprite("tip"), sprite("shaft"), sprite("feather")};
    private static final Item[] STATIONS = {Items.ARROW, MeowFletching.QUIVER, MeowFletching.PIERCING_PATTERN, Items.AMETHYST_SHARD};
    private static final int[] PAGES = {FletchingMenu.ARROWS_TAB, FletchingMenu.QUIVERS_TAB, FletchingMenu.BLUEPRINTS_TAB, FletchingMenu.INLAYS_TAB};
    private static final String[] NAMES = {"ammo", "quiver", "blueprints", "inlays"};
    private boolean firstOpen = true;
    private Button back;

    private static Identifier sprite(String path) {
        return Identifier.fromNamespaceAndPath(MeowFletching.ID, "container/fletching/" + path);
    }
    private final Button[] layouts = new Button[Quiver.LAYOUTS.size()];
    private final Button[] tabs = new Button[4];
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
        if (firstOpen && preferredNavigation == Navigation.DESK) sendPage(FletchingMenu.DESK);
        firstOpen = false;
        for (int i = 0; i < PAGES.length; i++) addTab(i);
        back = headerButton(114, "back", b -> select(FletchingMenu.DESK));
        var navigation = headerButton(136, "layout", b -> {
            var all = Navigation.values();
            preferredNavigation = all[(preferredNavigation.ordinal() + 1) % all.length];
            if (preferredNavigation == Navigation.DESK) sendPage(FletchingMenu.DESK);
            else if (menu.activeTab() == FletchingMenu.DESK) sendPage(FletchingMenu.ARROWS_TAB);
            rebuildWidgets();
        });
        navigation.setTooltip(Tooltip.create(label("bench.layout." + preferredNavigation.name().toLowerCase(java.util.Locale.ROOT))));
        var guide = headerButton(154, "hints", b -> {
            cyclingHints = !cyclingHints;
            b.setTooltip(Tooltip.create(label(cyclingHints ? "bench.hints.cycle" : "bench.hints.card")));
        });
        guide.setTooltip(Tooltip.create(label(cyclingHints ? "bench.hints.cycle" : "bench.hints.card")));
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
                int edge = selected ? 0xFF785225 : active ? 0xFF88785C : 0xFFABA18F;
                int fill = selected ? 0xFFF2D7A1 : active && isHoveredOrFocused() ? 0xFFE2D7BF : 0xFFCDC3AD;
                g.fill(x, y, x + width, y + height, edge);
                g.fill(x + 1, y + 1, x + width - 1, y + height - (selected ? 2 : 1), fill);
                int textWidth = font.width(getMessage());
                float scale = Math.min(1f, (width - 4f) / Math.max(1, textWidth));
                var pose = g.pose();
                pose.pushMatrix();
                pose.translate(x + width / 2f, y + (height - font.lineHeight * scale) / 2f);
                pose.scale(scale);
                g.text(font, getMessage(), -textWidth / 2, 0, active || selected ? 0xFF382D20 : 0xFF776F61, false);
                pose.popMatrix();
                if (isFocused()) g.outline(x + 1, y + 1, width - 2, height - 2, 0xFF705632);
            }
        });
    }

    private void addOrderChoices() {
        var modes = PocketOrder.values();
        int spareWidth = 160;
        for (PocketOrder mode : modes) spareWidth -= font.width(label("quiver.order." + mode.getSerializedName()));
        int x = leftPos + 8;
        for (PocketOrder mode : modes) {
            String key = "quiver.order." + mode.getSerializedName();
            var name = label(key);
            int padding = spareWidth / (modes.length - mode.ordinal());
            int choiceWidth = font.width(name) + padding;
            spareWidth -= padding;
            var choice = new Button(x, topPos + 75, choiceWidth, 13, name, button -> {
                if (Quiver.order(menu.quiver()) != mode) select(FletchingMenu.FIRST_ORDER + mode.ordinal());
            }, narration -> Quiver.order(menu.quiver()) == mode
                ? Component.translatable("meow_fletching.quiver.order.chosen", name) : narration.get()) {
                @Override
                protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
                    boolean chosen = Quiver.order(menu.quiver()) == mode;
                    int left = getX(), top = getY(), right = left + width - 1;
                    if (chosen) {
                        g.fill(left, top, right, top + height, 0xFF49301F);
                        g.fill(left + 1, top + 1, right - 1, top + height - 1, 0xFF704B2E);
                    } else if (isHoveredOrFocused()) {
                        g.fill(left, top, right, top + height, 0xFFE9DFC9);
                    }
                    g.text(font, name, left + (width - 1 - font.width(name)) / 2, top + 3,
                        chosen ? 0xFFFFF3D6 : 0xFF514539, false);
                    if (isFocused()) g.outline(left + 1, top + 1, width - 3, height - 2,
                        chosen ? 0xFFECC889 : 0xFF847153);
                }
            };
            choice.setTooltip(Tooltip.create(label(key + ".hint")));
            orders[mode.ordinal()] = addRenderableWidget(choice);
            x += choiceWidth;
        }
    }

    private void addHeadChoice(HeadShape shape) {
        var stack = new ItemStack(shape.point());
        var button = new Button(leftPos + 8 + 23 * shape.ordinal(), topPos + 23, 21, 19, stack.getHoverName(),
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

    private Button headerButton(int offset, String key, Button.OnPress press) {
        var button = addRenderableWidget(new Button(leftPos + offset, topPos + 3, 15, 14, label("bench." + key),
            press, narration -> narration.get()) {
            @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
                int x = getX(), y = getY(), ink = isHoveredOrFocused() ? 0xFF49321F : 0xFF796C54;
                if (isHoveredOrFocused()) g.fill(x, y, x + width, y + height, 0xFFF3E8CD);
                if (key.equals("layout")) {
                    g.outline(x + 3, y + 3, 9, 8, ink);
                    g.fill(x + 1, y + 4, x + 4, y + 6, ink);
                    g.fill(x + 1, y + 7, x + 4, y + 9, ink);
                } else if (key.equals("back")) {
                    g.fill(x + 4, y + 6, x + 12, y + 8, ink);
                    for (int i = 0; i < 4; i++) g.fill(x + 2 + i, y + 6 - i, x + 3 + i, y + 8 + i, ink);
                } else {
                    g.outline(x + 2, y + 2, 10, 9, ink);
                    g.fill(x + 4, y + 10, x + 6, y + 12, ink);
                    g.fill(x + 4, y + 5, x + 10, y + 6, ink);
                    g.fill(x + 4, y + 7, x + 8, y + 8, ink);
                }
            }
        });
        button.setTooltip(Tooltip.create(button.getMessage()));
        return button;
    }

    private void addTab(int index) {
        var name = label("tab." + NAMES[index]);
        var icon = STATIONS[index].getDefaultInstance();
        var nav = preferredNavigation;
        if (nav == Navigation.TOP && topPos < 19) nav = Navigation.SIDE;
        int tabWidth = Math.min(30 + java.util.Arrays.stream(NAMES).mapToInt(k -> font.width(label("tab." + k))).max().orElse(0), leftPos);
        if (tabWidth < 52) tabWidth = 22;
        boolean desk = nav == Navigation.DESK, top = nav == Navigation.TOP;
        boolean right = nav == Navigation.SPLIT && index >= 2;
        int x = desk ? -2 + index * 45 : top ? 4 + 42 * index : right ? imageWidth : -tabWidth;
        int y = desk ? 26 : top ? -18 : 4 + (nav == Navigation.SPLIT ? index % 2 : index) * 21;
        int w = desk ? 44 : top ? 41 : tabWidth, h = desk ? 54 : 20;
        tabs[index] = addRenderableWidget(new Button(leftPos + x, topPos + y, w, h, name,
            button -> select(PAGES[index]), narration -> narration.get()) {
            @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
                int x = getX(), y = getY();
                boolean hover = isHoveredOrFocused(), selected = menu.activeTab() == PAGES[index];
                if (desk) {
                    int step = index % 2 == 0 ? 0 : 3;
                    var pose = g.pose();
                    pose.pushMatrix();
                    pose.translate(x + 10, y + 7 + step - (hover ? 2 : 0));
                    pose.scale(1.5f);
                    g.fakeItem(icon, 0, 0);
                    pose.popMatrix();
                    int tw = font.width(name);
                    float scale = Math.min(1f, (w - 6f) / tw);
                    int half = Math.min((w - 2) / 2, (tw + 6) / 2);
                    g.fill(x + w / 2 - half, y + 37, x + w / 2 + half, y + 49, hover ? 0xFF705032 : 0xFFDAC093);
                    pose.pushMatrix();
                    pose.translate(x + w / 2f, y + 43 - 4 * scale);
                    pose.scale(scale);
                    g.text(font, name, -tw / 2, 0, hover ? 0xFFFFE8BC : 0xFF4D3827, false);
                    pose.popMatrix();
                } else {
                    int edge = 0xFF62533D, fill = selected ? 0xFFEDDBB5 : hover ? 0xFFDDCEAE : 0xFFB9AC90;
                    g.fill(x + 1, y, x + w - 1, y + h, edge);
                    g.fill(x, y + 1, x + w, y + h - 1, edge);
                    g.fill(x + 1, y + 1, x + w - 1, y + h - 2, fill);
                    g.fill(x + 2, y + 1, x + w - 2, y + 2, 0xFFEDDFC2);
                    boolean named = !top && w >= 52;
                    g.fakeItem(icon, x + (named ? 4 : (w - 16) / 2), y + 1);
                    if (named) g.text(font, name, x + 23, y + 6, 0xFF493A28, false);
                    if (selected) g.fill(x + 3, y + h - 3, x + w - 3, y + h - 2, 0xFF9C6231);
                }
            }
        });
        if (!desk && (top || w < 52)) tabs[index].setTooltip(Tooltip.create(name));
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
        boolean desk = preferredNavigation == Navigation.DESK;
        back.visible = desk && menu.activeTab() != FletchingMenu.DESK;
        for (Button button : tabs) button.visible = !desk || menu.activeTab() == FletchingMenu.DESK;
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
        if (!cyclingHints && hoveredSlot != null && hoveredSlot.isActive() && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()) {
            var choices = WorkbenchGuide.examples(menu, hoveredSlot);
            if (!choices.isEmpty()) {
                graphics.nextStratum();
                WorkbenchGuide.card(graphics, font, hoveredSlot, choices, mouseX, mouseY, width, height);
            }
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
        boolean desk = menu.activeTab() == FletchingMenu.DESK;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, desk ? DESK : BENCH,
            x + (desk ? -6 : 4), y + (desk ? 17 : 21), desk ? 188 : 168, desk ? 72 : 68);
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
            if (slot.hasItem() || slot.index == FletchingMenu.OUTPUT) continue;
            if (cyclingHints && over && menu.getCarried().isEmpty()) {
                var examples = WorkbenchGuide.examples(menu, slot);
                if (!examples.isEmpty()) {
                    int frame = (int)((minecraft.level.getGameTime() / 25) % examples.size());
                    graphics.fakeItem(examples.get(frame).getDefaultInstance(), left, top);
                    continue;
                }
            }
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
        if (desk) return;
        if (menu.activeTab() == FletchingMenu.BLUEPRINTS_TAB) {
            graphics.text(font, label("shelf.title"), x + 12, y + 27, 0xFF514539, false);
            return;
        }
        if (menu.activeTab() == FletchingMenu.INLAYS_TAB) {
            graphics.text(font, label("inlay.arrow"), x + 10, y + 30, 0xFF514539, false);
            graphics.text(font, label("inlay.material"), x + 67, y + 30, 0xFF514539, false);
            var arrow = menu.getSlot(FletchingMenu.INLAY_ARROW).getItem();
            var upgrades = dev.meow.fletching.ArrowInlays.of(arrow);
            var result = menu.getSlot(FletchingMenu.OUTPUT).getItem();
            Component info;
            if (arrow.isEmpty()) info = label("inlay.batch");
            else if (result.isEmpty()) info = Component.translatable("meow_fletching.inlay.slots", upgrades.effects().size(), upgrades.capacity());
            else {
                var next = dev.meow.fletching.ArrowInlays.of(result);
                info = Component.translatable("meow_fletching.inlay.preview", upgrades.effects().size(), upgrades.capacity(), next.effects().size(), next.capacity());
            }
            graphics.text(font, info, x + 10, y + 70, 0xFF514539, false);
            graphics.text(font, Component.literal("+"), x + 54, y + 50, 0xFF756444, false);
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
