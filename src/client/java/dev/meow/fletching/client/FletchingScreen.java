package dev.meow.fletching.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.meow.fletching.ArrowParts;
import dev.meow.fletching.BenchTool;
import dev.meow.fletching.BlueprintShelf;
import dev.meow.fletching.FletchingMenu;
import dev.meow.fletching.HeadShape;
import dev.meow.fletching.MeowFletching;
import dev.meow.fletching.PocketOrder;
import dev.meow.fletching.Quiver;
import dev.meow.fletching.ShaftUpgrade;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The fletching table as a wooden workbench: a dark frame with a light board, tabs carved from the
 * same wood, sockets for every slot and the vanilla inventory below. Layout follows mockup v6.
 */
public final class FletchingScreen extends AbstractContainerScreen<FletchingMenu> {
    private static final Identifier FRAME = sprite("frame"), BOARD = sprite("board"), TAB_WOOD = sprite("tabs");
    private static final int[] PAGES = {FletchingMenu.ARROWS_TAB, FletchingMenu.PARTS_TAB, FletchingMenu.BLUEPRINTS_TAB,
        FletchingMenu.INLAYS_TAB, FletchingMenu.QUIVERS_TAB};
    private static final String[] NAMES = {"ammo", "parts", "blueprints", "inlays", "quiver"};
    private static final Item[] ICONS = {Items.ARROW, MeowFletching.FLINT_POINT, MeowFletching.BARBED_PATTERN,
        Items.AMETHYST_SHARD, MeowFletching.QUIVER};
    /** Board content origin inside the frame. Everything on a page is placed relative to it. */
    private static final int BX = 7, BY = 16;
    private static final int TAB_TOP = 16, TAB_PITCH = 21, TAB_HEIGHT = 20, TAB_WIDTH = 68;
    private static final int NOTE_X = 180, NOTE_Y = 18, NOTE_W = 96, NOTE_ROW = 14;
    private static final int[] LAYOUT_COUNTS = {1, 2, 4, 8};

    private static final int SOCKET = 0xFF8A6340, SOCKET_DARK = 0xFF4A2F18, SOCKET_MID = 0xFF6E4C2C, SOCKET_LIGHT = 0xFFE2C08A;
    private static final int INK = 0xFF4B351F, TITLE = 0xFFF3E2B8, TITLE_SHADOW = 0xFF2E1C0E;
    private static final int[][] ARROW = {{0, 5, 14, 3, 0xFF6A4626}, {0, 8, 14, 1, 0xFFD2AB73}, {13, 1, 2, 11, 0xFF6A4626},
        {15, 2, 2, 9, 0xFF6A4626}, {17, 4, 2, 5, 0xFF6A4626}, {19, 6, 1, 1, 0xFF6A4626}, {15, 11, 2, 1, 0xFFD2AB73}, {17, 9, 2, 1, 0xFFD2AB73}};
    private static final int[][] DOWN = {{3, 0, 1, 3, 0xFF6A4626}, {0, 3, 7, 1, 0xFF6A4626}, {1, 4, 5, 1, 0xFF6A4626},
        {2, 5, 3, 1, 0xFF6A4626}, {3, 6, 1, 1, 0xFF6A4626}};
    private static final int[][] BIG_LOCK = {{2, 0, 7, 1, 0xFF5A3C20}, {1, 1, 2, 5, 0xFF5A3C20}, {8, 1, 2, 5, 0xFF5A3C20},
        {0, 5, 11, 8, 0xFF5A3C20}, {1, 6, 9, 6, 0xFFB08A50}, {4, 8, 3, 2, 0xFF3B2716}, {5, 10, 1, 2, 0xFF3B2716}};
    private static final int[][] LOCK = {{1, 0, 3, 1, 0xFF5A4630}, {1, 0, 1, 3, 0xFF5A4630}, {3, 0, 1, 3, 0xFF5A4630},
        {0, 2, 5, 4, 0xFF5A4630}, {2, 3, 1, 2, 0xFFC9A26A}};
    private static final int[][] VISE = {{31, 41, 18, 26}, {73, 41, 18, 26}, {27, 67, 68, 6}, {35, 73, 6, 10}, {81, 73, 6, 10},
        {91, 51, 6, 4}, {97, 46, 2, 14}};

    private final List<Peg> pegs = new ArrayList<>();
    private final Peg[] tabs = new Peg[PAGES.length];
    private final Peg[] shapes = new Peg[HeadShape.values().length];
    private final Peg[] layouts = new Peg[LAYOUT_COUNTS.length];
    private final Peg[] orders = new Peg[PocketOrder.values().length];
    private final Peg[] notes = new Peg[FletchingMenu.SUPPLIES.size()];

    public FletchingScreen(FletchingMenu handler, Inventory inventory, Component title) {
        super(handler, inventory, title, 176, 222);
        inventoryLabelY = 130;
    }

    private static Identifier sprite(String path) {
        return Identifier.fromNamespaceAndPath(MeowFletching.ID, "container/fletching/" + path);
    }

    private static Component label(String name) { return Component.translatable("meow_fletching." + name); }

    private static Component red(Component text) { return text.copy().withStyle(ChatFormatting.RED); }

    private static Component gray(Component text) { return text.copy().withStyle(ChatFormatting.GRAY); }

    // ---------- widgets ----------

    /** A wooden control drawn by the screen. Tooltips come from {@link #tip} so they follow live state. */
    /** The page tabs hang left of the board and the inlay note right of it; item list overlays such as JEI keep clear of them. */
    public List<net.minecraft.client.renderer.Rect2i> extraAreas() {
        var areas = new ArrayList<net.minecraft.client.renderer.Rect2i>();
        for (var tab : tabs) {
            if (tab != null) areas.add(new net.minecraft.client.renderer.Rect2i(tab.getX(), tab.getY(), tab.getWidth(), tab.getHeight()));
        }
        // The inlay note hangs right of the board: JEI must not draw its item list over it or take its scrolling.
        if (pageOpen(FletchingMenu.INLAYS_TAB)) areas.add(new net.minecraft.client.renderer.Rect2i(leftPos + NOTE_X, topPos + NOTE_Y, NOTE_W, noteHeight()));
        return areas;
    }

    /** Centres of the wooden controls and of the inlay note, where a gamepad cursor (Controlify) should snap. */
    public List<int[]> snapPoints() {
        var points = new ArrayList<int[]>();
        for (var peg : pegs) {
            if (peg.isVisible() && peg.isActive()) points.add(new int[] {peg.getX() + peg.getWidth() / 2, peg.getY() + peg.getHeight() / 2});
        }
        if (pageOpen(FletchingMenu.INLAYS_TAB)) points.add(new int[] {leftPos + NOTE_X + NOTE_W / 2, topPos + NOTE_Y + noteHeight() / 2});
        return points;
    }

    private final class Peg extends Button {
        private final Draw draw;
        private final Supplier<List<Component>> tip;

        Peg(int x, int y, int width, int height, Component message, OnPress press, Draw draw, Supplier<List<Component>> tip) {
            super(x, y, width, height, message, press, DEFAULT_NARRATION);
            this.draw = draw;
            this.tip = tip;
        }

        @Override protected void extractContents(GuiGraphicsExtractor g) { draw.draw(g, this); }

        boolean over(double mouseX, double mouseY) {
            return visible && mouseX >= getX() && mouseX < getX() + width && mouseY >= getY() && mouseY < getY() + height;
        }
    }

    private interface Draw { void draw(GuiGraphicsExtractor g, Peg peg); }

    private Peg peg(int x, int y, int width, int height, Component message, Button.OnPress press, Draw draw, Supplier<List<Component>> tip) {
        var peg = addRenderableWidget(new Peg(x, y, width, height, message, press, draw, tip));
        pegs.add(peg);
        return peg;
    }

    @Override
    protected void init() {
        super.init();
        pegs.clear();
        for (int i = 0; i < PAGES.length; i++) {
            int index = i;
            tabs[i] = peg(leftPos - TAB_WIDTH, topPos + TAB_TOP + i * TAB_PITCH, TAB_WIDTH, TAB_HEIGHT, label("tab." + NAMES[i]),
                b -> select(PAGES[index]), (g, b) -> drawTab(g, b, index), () -> tabTip(index));
        }
        for (var shape : HeadShape.values()) {
            shapes[shape.ordinal()] = peg(leftPos + BX + 38 + 22 * shape.ordinal(), topPos + BY + 53, 20, 18,
                new ItemStack(shape.point()).getHoverName(), b -> select(FletchingMenu.FIRST_SHAPE + shape.ordinal()),
                (g, b) -> drawShape(g, b, shape), () -> shapeTip(shape));
        }
        for (int i = 0; i < LAYOUT_COUNTS.length; i++) {
            int count = LAYOUT_COUNTS[i];
            layouts[i] = peg(leftPos + BX + 6 + 39 * i, topPos + BY + 46, 36, 18, layoutText(count),
                b -> select(FletchingMenu.FIRST_LAYOUT + count - 1), (g, b) -> drawToken(g, b, Quiver.slots(menu.quiver()) == count
                    && Quiver.isQuiver(menu.quiver())), () -> layoutTip(count));
        }
        for (var mode : PocketOrder.values()) {
            String key = "quiver.order." + mode.getSerializedName();
            orders[mode.ordinal()] = peg(leftPos + BX + 6 + 52 * mode.ordinal(), topPos + BY + 78, 48, 18, label(key),
                b -> select(FletchingMenu.FIRST_ORDER + mode.ordinal()),
                (g, b) -> drawToken(g, b, Quiver.isQuiver(menu.quiver()) && Quiver.order(menu.quiver()) == mode), () -> orderTip(mode));
        }
        for (int i = 0; i < notes.length; i++) {
            int supply = i;
            notes[i] = peg(leftPos + NOTE_X + 3, topPos + NOTE_Y + 8 + i * NOTE_ROW, NOTE_W - 6, NOTE_ROW - 1,
                FletchingMenu.SUPPLIES.get(i).getDefaultInstance().getHoverName(), b -> select(FletchingMenu.FIRST_INLAY_PICK + supply),
                (g, b) -> drawNoteRow(g, b, supply), () -> noteTip(supply));
        }
        updateWidgets();
    }

    private Component layoutText(int count) {
        int capacity = Quiver.isQuiver(menu.quiver()) ? Quiver.totalCapacity(menu.quiver()) : 64;
        return Component.literal(count + " × " + capacity / count);
    }

    private void select(int id) {
        if (minecraft.gameMode != null && menu.clickMenuButton(minecraft.player, id))
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        updateWidgets();
    }

    private boolean pageOpen(int page) { return menu.activeTab() == page && menu.lockedUpgrade() == 0; }

    private void updateWidgets() {
        boolean named = leftPos >= TAB_WIDTH + 2;
        for (int i = 0; i < tabs.length; i++) {
            boolean on = menu.activeTab() == PAGES[i];
            int width = named ? TAB_WIDTH : 22;
            tabs[i].setWidth(on ? width + 3 : width);
            tabs[i].setX(leftPos - width - (on ? 1 : 0));
            tabs[i].setY(topPos + TAB_TOP + i * TAB_PITCH);
        }
        for (var shape : HeadShape.values()) {
            var button = shapes[shape.ordinal()];
            button.setVisible(pageOpen(FletchingMenu.PARTS_TAB) && menu.shapingHead());
            button.active = menu.supports(shape);
            var material = menu.headMaterial();
            button.setMessage(new ItemStack(material == null ? shape.point() : material.point(shape)).getHoverName());
        }
        var quiver = menu.quiver();
        boolean holding = Quiver.isQuiver(quiver);
        boolean quiverPage = pageOpen(FletchingMenu.QUIVERS_TAB);
        for (int i = 0; i < layouts.length; i++) {
            int count = LAYOUT_COUNTS[i];
            layouts[i].setVisible(quiverPage);
            layouts[i].setMessage(layoutText(count));
            layouts[i].active = holding && Quiver.layouts(quiver).contains(count) && Quiver.slots(quiver) != count
                && Quiver.repack(quiver, count) != null;
        }
        for (var mode : PocketOrder.values()) {
            orders[mode.ordinal()].setVisible(quiverPage);
            orders[mode.ordinal()].active = holding && Quiver.slots(quiver) > 1;
        }
        boolean inlays = pageOpen(FletchingMenu.INLAYS_TAB);
        for (int i = 0; i < notes.length; i++) {
            notes[i].setVisible(inlays);
            notes[i].active = menu.hasStorage() && menu.storedSupply(i) > 0;
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateWidgets();
    }

    // ---------- tooltips ----------

    private List<Component> tabTip(int index) {
        if (menu.pageAvailable(PAGES[index])) return leftPos >= TAB_WIDTH + 2 ? List.of() : List.of(label("tab." + NAMES[index]));
        return List.of(label("tab." + NAMES[index]), red(label("tab.locked")));
    }

    private List<Component> shapeTip(HeadShape shape) {
        var name = shapes[shape.ordinal()].getMessage();
        return menu.supports(shape) ? List.of(name) : List.of(name, red(label("pattern.missing")));
    }

    private List<Component> layoutTip(int count) {
        var quiver = menu.quiver();
        var text = layoutText(count);
        if (!Quiver.isQuiver(quiver)) return List.of(text, red(label("quiver.insert")));
        if (!Quiver.layouts(quiver).contains(count)) return List.of(text, red(label("quiver.layout.big")));
        if (Quiver.slots(quiver) != count && Quiver.repack(quiver, count) == null) return List.of(text, red(label("quiver.unload")));
        return List.of(text);
    }

    private List<Component> orderTip(PocketOrder mode) {
        String key = "quiver.order." + mode.getSerializedName();
        if (!Quiver.isQuiver(menu.quiver())) return List.of(label(key), red(label("quiver.insert")));
        if (Quiver.slots(menu.quiver()) < 2) return List.of(label(key), red(label("quiver.order.single")));
        return List.of(label(key), gray(label(key + ".hint")));
    }

    private List<Component> noteTip(int supply) {
        var lines = new ArrayList<Component>();
        lines.add(FletchingMenu.SUPPLIES.get(supply).getDefaultInstance().getHoverName());
        lines.add(label("note." + supply).copy().withStyle(ChatFormatting.AQUA));
        if (menu.hasStorage()) lines.add(menu.storedSupply(supply) > 0
            ? gray(Component.translatable("meow_fletching.note.stock", menu.storedSupply(supply))) : red(label("note.none")));
        return lines;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        if (!menu.getCarried().isEmpty()) return;
        for (var peg : pegs) {
            if (!peg.over(mouseX, mouseY)) continue;
            var lines = peg.tip.get();
            if (!lines.isEmpty()) graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
            return;
        }
        if (pageOpen(FletchingMenu.INLAYS_TAB) && menu.hasStorage() && menu.getSlot(FletchingMenu.INLAY_MATERIAL).getItem().isEmpty()
            && isHovering(60, 27, 16, 16, mouseX, mouseY)) {
            int supply = menu.storedInlay();
            graphics.setComponentTooltipForNextFrame(font, supply < 0 ? List.of(label("guide.inlay"), red(label("note.empty")))
                : noteTip(supply), mouseX, mouseY);
            return;
        }
        var hoveredWidget = getHoveredSlot();
        var hoveredSlot = hoveredWidget == null ? null : hoveredWidget.slot();
        if (hoveredSlot == null || !hoveredSlot.isActive() || hoveredSlot.hasItem()) return;
        if (hoveredSlot.index == FletchingMenu.PATTERN_SLOT && !menu.storedPatterns().isEmpty()) {
            var pattern = menu.selectedPattern();
            graphics.setComponentTooltipForNextFrame(font, List.of(pattern == null ? label("pattern.basic")
                : pattern.getDefaultInstance().getHoverName(), gray(label("pattern.stored"))), mouseX, mouseY);
            return;
        }
        var choices = WorkbenchGuide.examples(menu, hoveredSlot);
        if (!choices.isEmpty()) {
            graphics.nextStratum();
            WorkbenchGuide.card(graphics, font, hoveredSlot, choices, mouseX, mouseY, width, height);
        }
    }

    // ---------- input ----------

    private boolean cyclesPattern(double mouseX, double mouseY) {
        var slot = menu.getSlot(FletchingMenu.PATTERN_SLOT);
        return slot.isActive() && !slot.hasItem() && menu.getCarried().isEmpty() && !menu.storedPatterns().isEmpty()
            && isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY);
    }

    private boolean overNote(double mouseX, double mouseY) {
        return pageOpen(FletchingMenu.INLAYS_TAB) && mouseX >= leftPos + NOTE_X && mouseX < leftPos + NOTE_X + NOTE_W
            && mouseY >= topPos + NOTE_Y && mouseY < topPos + NOTE_Y + noteHeight();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (cyclesPattern(event.x(), event.y())) {
            // MC 26.3 numbers mouse buttons LEFT = 1, RIGHT = 3: always compare with InputConstants, never a bare number.
            select(event.button() == InputConstants.MOUSE_BUTTON_RIGHT ? FletchingMenu.PREVIOUS_PATTERN : FletchingMenu.NEXT_PATTERN);
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0 && cyclesPattern(mouseX, mouseY)) {
            select(scrollY > 0 ? FletchingMenu.PREVIOUS_PATTERN : FletchingMenu.NEXT_PATTERN);
            return true;
        }
        if (scrollY != 0 && overNote(mouseX, mouseY) && menu.hasStorage()) {
            int size = FletchingMenu.SUPPLIES.size(), at = Math.max(0, menu.storedInlay()), step = scrollY > 0 ? -1 : 1;
            for (int i = 1; i < size; i++) {
                int next = Math.floorMod(at + step * i, size);
                if (menu.storedSupply(next) > 0) {
                    select(FletchingMenu.FIRST_INLAY_PICK + next);
                    break;
                }
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY) {
        for (var tab : tabs) if (tab != null && tab.over(mouseX, mouseY)) return false;
        if (overNote(mouseX, mouseY)) return false;
        return super.hasClickedOutside(mouseX, mouseY);
    }

    // ---------- drawing kit ----------

    private static void rects(GuiGraphicsExtractor g, int x, int y, int[][] rects) {
        for (var r : rects) g.fill(x + r[0], y + r[1], x + r[0] + r[2], y + r[1] + r[3], r[4]);
    }

    private static void socket(GuiGraphicsExtractor g, int x, int y, int size, boolean need) {
        g.fill(x, y, x + size, y + size, need ? 0xFF9A4A32 : SOCKET);
        g.fill(x, y, x + size, y + 2, SOCKET_MID);
        g.fill(x, y, x + 2, y + size, SOCKET_MID);
        g.fill(x, y, x + size, y + 1, SOCKET_DARK);
        g.fill(x, y, x + 1, y + size, SOCKET_DARK);
        g.fill(x, y + size - 1, x + size, y + size, SOCKET_LIGHT);
        g.fill(x + size - 1, y + 1, x + size, y + size, SOCKET_LIGHT);
        if (need) g.outline(x - 1, y - 1, size + 2, size + 2, 0xFFE8402E);
    }

    private static void groove(GuiGraphicsExtractor g, int x, int y, int width, int alpha) {
        g.fill(x, y, x + width, y + 6, alpha | 0x7A5230);
        g.fill(x, y, x + width, y + 1, alpha | 0x4A2F18);
        g.fill(x, y + 5, x + width, y + 6, alpha | 0xCFA56E);
    }

    private static void peg(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x, y, x + 4, y + 3, 0xFF3B2716);
        g.fill(x, y, x + 4, y + 1, 0xFF6E4F2C);
    }

    private static void strap(GuiGraphicsExtractor g, int x, int y, int width, int height) {
        g.fill(x, y, x + width, y + height, 0xFF7B4B2B);
        g.fill(x, y, x + width, y + 1, 0xFF9B6640);
        g.fill(x, y + height - 1, x + width, y + height, 0xFF4C2B16);
        for (int dx = x + 2; dx < x + width - 2; dx += 5) {
            int end = Math.min(dx + 3, x + width - 2);
            g.fill(dx, y + 2, end, y + 3, 0xFFC8955C);
            g.fill(dx, y + height - 3, end, y + height - 2, 0xFFC8955C);
        }
    }

    private static void metal(GuiGraphicsExtractor g, int x, int y, int width, int height) {
        g.fill(x, y, x + width, y + height, 0xFF7C7D84);
        g.fill(x, y, x + width, y + 1, 0xFFB4B5BD);
        g.fill(x, y, x + 1, y + height, 0xFFB4B5BD);
        g.fill(x, y + height - 1, x + width, y + height, 0xFF46474D);
        g.fill(x + width - 1, y + 1, x + width, y + height, 0xFF46474D);
    }

    private void scaledItem(GuiGraphicsExtractor g, ItemStack stack, int x, int y, float scale) {
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(scale);
        g.fakeItem(stack, 0, 0);
        pose.popMatrix();
    }

    /** A faded item that tells what belongs in an empty socket. */
    private void ghost(GuiGraphicsExtractor g, ItemStack stack, int x, int y, int count) {
        g.fakeItem(stack, x, y);
        g.fill(x, y, x + 16, y + 16, 0x998A6340);
        if (count > 1) g.itemDecorations(font, stack.copyWithCount(count), x, y);
    }

    private static <T> T cycle(List<T> choices) {
        return choices.get((int) (System.currentTimeMillis() / 1000 % choices.size()));
    }

    private void fitText(GuiGraphicsExtractor g, Component text, int centerX, int y, int maxWidth, int color, int shadow) {
        int textWidth = font.width(text);
        float scale = Math.min(1f, maxWidth / (float) Math.max(1, textWidth));
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(centerX - textWidth * scale / 2f, y + (1 - scale) * font.lineHeight / 2f);
        pose.scale(scale);
        if (shadow != 0) g.text(font, text, 1, 1, shadow, false);
        g.text(font, text, 0, 0, color, false);
        pose.popMatrix();
    }

    private void smallText(GuiGraphicsExtractor g, Component text, int x, int y, int color) {
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(0.75f);
        g.text(font, text, 0, 0, color, false);
        pose.popMatrix();
    }

    // ---------- widgets drawing ----------

    private void drawTab(GuiGraphicsExtractor g, Peg tab, int index) {
        int x = tab.getX(), y = tab.getY(), w = tab.getWidth(), h = tab.getHeight();
        boolean on = menu.activeTab() == PAGES[index];
        boolean locked = !menu.pageAvailable(PAGES[index]);
        g.fill(x, y, x + w, y + h, 0xFF1C1108);
        g.blitSprite(GuiPipeline.TEXTURED, TAB_WOOD, 76, 110, 0, index * TAB_PITCH, x + 1, y + 1, w - 1, h - 2);
        g.fill(x + 1, y + 1, x + w, y + 2, 0xFFA57A4C);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, 0xFFA57A4C);
        if (on) g.fill(x + 1, y + h - 2, x + w, y + h - 1, 0xFF3A2513);
        else g.fill(x + 1, y + 1, x + w, y + h - 1, locked ? 0x99140A04 : (tab.isHovered() || tab.isFocused()) ? 0x2E140A04 : 0x57140A04);
        g.fakeItem(ICONS[index].getDefaultInstance(), x + 4, y + 2);
        if (locked) g.fill(x + 4, y + 2, x + 20, y + 18, 0xA0402A16);
        if (w > 30) {
            var name = tab.getMessage();
            int color = on ? 0xFFFFF3CF : locked ? 0xFF8F7A5C : 0xFFE3CFA3;
            int room = w - 25;
            float scale = Math.min(1f, room / (float) Math.max(1, font.width(name)));
            var pose = g.pose();
            pose.pushMatrix();
            pose.translate(x + 22, y + 7 + (1 - scale) * 4);
            pose.scale(scale);
            g.text(font, name, 1, 1, TITLE_SHADOW, false);
            g.text(font, name, 0, 0, color, false);
            pose.popMatrix();
        }
        if (locked) scaledItem(g, BlueprintShelf.plan(FletchingMenu.upgradeFor(PAGES[index])).getDefaultInstance(), x + w - 12, y + h - 12, 9 / 16f);
    }

    private void tokenBase(GuiGraphicsExtractor g, Peg peg, boolean on) {
        int x = peg.getX(), y = peg.getY() + (on ? 1 : 0), w = peg.getWidth(), h = peg.getHeight();
        boolean off = !peg.active && !on;
        int fill = on ? 0xFF8F6A40 : off ? 0xFFA58A68 : (peg.isHovered() || peg.isFocused()) ? 0xFFD6B07A : 0xFFC9A26A;
        if (on) g.outline(x - 1, y - 1, w + 2, h + 2, 0xFFF2C94C);
        else g.fill(x, y + h, x + w, y + h + 1, 0xFF2E1D10);
        g.fill(x, y, x + w, y + h, fill);
        int light = on ? 0xFF5A3C20 : 0xFFECD3A0, dark = on ? 0xFFB78D5B : 0xFF7D5631;
        g.fill(x, y, x + w, y + 1, light);
        g.fill(x, y, x + 1, y + h, light);
        g.fill(x, y + h - 1, x + w, y + h, dark);
        g.fill(x + w - 1, y + 1, x + w, y + h, dark);
    }

    private void drawToken(GuiGraphicsExtractor g, Peg peg, boolean on) {
        tokenBase(g, peg, on);
        boolean off = !peg.active && !on;
        fitText(g, peg.getMessage(), peg.getX() + peg.getWidth() / 2, peg.getY() + (on ? 6 : 5), peg.getWidth() - 4,
            on ? 0xFFFFF3CF : off ? 0xFF6D5A42 : 0xFF3B2716, on ? 0xFF3B2716 : 0);
        if (off && Quiver.isQuiver(menu.quiver())) rects(g, peg.getX() + peg.getWidth() - 6, peg.getY() + 1, LOCK);
    }

    private void drawShape(GuiGraphicsExtractor g, Peg peg, HeadShape shape) {
        boolean on = menu.selectedShape() == shape && menu.supports(shape);
        tokenBase(g, peg, on);
        var material = menu.headMaterial();
        int x = peg.getX() + 2, y = peg.getY() + 1 + (on ? 1 : 0);
        g.fakeItem(new ItemStack(material == null ? shape.point() : material.point(shape)), x, y);
        if (!peg.active) {
            g.fill(x, y, x + 16, y + 16, 0xA6A58A68);
            rects(g, peg.getX() + peg.getWidth() - 6, peg.getY() + 1, LOCK);
        }
    }

    private void drawNoteRow(GuiGraphicsExtractor g, Peg row, int supply) {
        int x = row.getX(), y = row.getY(), w = row.getWidth(), h = row.getHeight();
        boolean storage = menu.hasStorage();
        boolean none = storage && menu.storedSupply(supply) == 0;
        boolean selected = storage ? menu.storedInlay() == supply
            : menu.getSlot(FletchingMenu.INLAY_MATERIAL).getItem().is(FletchingMenu.SUPPLIES.get(supply));
        if (selected) {
            g.fill(x, y, x + w, y + h, 0xFFE3C98C);
            g.outline(x, y, w, h, 0xFFB8892F);
        } else if (row.active && (row.isHovered() || row.isFocused())) g.fill(x, y, x + w, y + h, 0x26A0783C);
        scaledItem(g, FletchingMenu.SUPPLIES.get(supply).getDefaultInstance(), x + 1, y + 1, 0.75f);
        if (none) g.fill(x + 1, y + 1, x + 13, y + 13, 0xA6EFE3C2);
        int color = none ? 0xFFA8987C : INK;
        var text = label("note.short." + supply);
        int room = w - 16 - (storage ? 14 : 2);
        float scale = Math.min(0.75f, room / (float) Math.max(1, font.width(text)));
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(x + 15, y + (h - font.lineHeight * scale) / 2f + 0.5f);
        pose.scale(scale);
        g.text(font, text, 0, 0, color, false);
        pose.popMatrix();
        if (storage) {
            var count = Component.literal(Integer.toString(menu.storedSupply(supply)));
            smallText(g, count, x + w - 2 - (int) Math.ceil(font.width(count) * 0.75f), y + 4, 0xFF7A6440);
        }
    }

    // ---------- background ----------

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        int page = 0;
        for (int i = 0; i < PAGES.length; i++) if (PAGES[i] == menu.activeTab()) page = i;
        var heading = Component.empty().append(title).append(" · ").append(label("tab." + NAMES[page]));
        graphics.text(font, heading, 9, 6, TITLE_SHADOW, false);
        graphics.text(font, heading, 8, 5, TITLE, false);
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFF404040, false);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        int x = leftPos, y = topPos;
        drawInventoryPanel(graphics, x, y);
        graphics.blitSprite(GuiPipeline.TEXTURED, FRAME, x, y, 176, 126);
        graphics.outline(x, y, 176, 126, 0xFF1C1108);
        graphics.fill(x + 1, y + 1, x + 175, y + 2, 0xFFA57A4C);
        graphics.fill(x + 1, y + 1, x + 2, y + 125, 0xFFA57A4C);
        graphics.fill(x + 174, y + 2, x + 175, y + 125, 0xFF3A2513);
        graphics.outline(x + 6, y + 15, 164, 110, 0xFF2E1D10);
        graphics.blitSprite(GuiPipeline.TEXTURED, BOARD, 164, 110, 1, 1, x + BX, y + BY, 162, 108);
        graphics.fill(x + BX, y + BY, x + BX + 162, y + BY + 1, 0xFFD6B27A);
        graphics.fill(x + BX, y + BY, x + BX + 1, y + BY + 108, 0xFFD6B27A);
        graphics.fill(x + BX, y + BY + 107, x + BX + 162, y + BY + 108, 0xFF7A5530);
        graphics.fill(x + BX + 161, y + BY + 1, x + BX + 162, y + BY + 108, 0xFF7A5530);
        int bx = x + BX, by = y + BY;
        if (menu.lockedUpgrade() != 0) drawLocked(graphics, bx, by);
        else drawPage(graphics, bx, by);
        drawSockets(graphics, x, y);
    }

    private void drawInventoryPanel(GuiGraphicsExtractor g, int x, int y) {
        int top = y + 124, bottom = y + 222;
        g.fill(x, top, x + 176, bottom, 0xFF000000);
        g.fill(x + 1, top, x + 175, bottom - 1, 0xFFC6C6C6);
        g.fill(x + 1, top, x + 3, bottom - 1, 0xFFFFFFFF);
        g.fill(x + 173, top, x + 175, bottom - 1, 0xFF555555);
        g.fill(x + 3, bottom - 3, x + 175, bottom - 1, 0xFF555555);
        for (int i = 4; i < FletchingMenu.HOLDER; i++) {
            var slot = menu.getSlot(i);
            int left = x + slot.x - 1, slotTop = y + slot.y - 1;
            g.fill(left, slotTop, left + 18, slotTop + 18, 0xFF8B8B8B);
            g.fill(left, slotTop, left + 17, slotTop + 1, 0xFF373737);
            g.fill(left, slotTop, left + 1, slotTop + 17, 0xFF373737);
            g.fill(left + 1, slotTop + 17, left + 18, slotTop + 18, 0xFFFFFFFF);
            g.fill(left + 17, slotTop + 1, left + 18, slotTop + 18, 0xFFFFFFFF);
        }
    }

    private void drawLocked(GuiGraphicsExtractor g, int bx, int by) {
        rects(g, bx + 76, by + 22, BIG_LOCK);
        groove(g, bx + 40, by + 72, 84, 0x80000000);
        String key = switch (menu.lockedUpgrade()) {
            case BlueprintShelf.STORAGE -> "plan.storage.hint";
            case BlueprintShelf.INLAYS -> "plan.inlays.hint";
            default -> "plan.quivers.hint";
        };
        int line = by + 84;
        for (var row : font.split(label(key), 200)) {
            var pose = g.pose();
            pose.pushMatrix();
            pose.translate(bx + 81 - font.width(row) * 0.375f, line);
            pose.scale(0.75f);
            g.text(font, row, 0, 0, INK, false);
            pose.popMatrix();
            line += 7;
        }
    }

    private void toolRack(GuiGraphicsExtractor g, int bx, int by) {
        g.fill(bx + 4, by + 5, bx + 68, by + 8, 0xFF5B3B20);
        g.fill(bx + 4, by + 8, bx + 68, by + 9, 0xFFD1AA72);
        for (int i = 0; i < 3; i++) peg(g, bx + 13 + 21 * i, by + 3);
    }

    private void drawPage(GuiGraphicsExtractor g, int bx, int by) {
        int page = menu.activeTab();
        if (page == FletchingMenu.ARROWS_TAB || page == FletchingMenu.PARTS_TAB) {
            toolRack(g, bx, by);
            peg(g, bx + 149, by + 3);
            if (page == FletchingMenu.ARROWS_TAB) {
                var upgrade = menu.tuning();
                boolean open = menu.getSlot(FletchingMenu.TIP).isActive() || menu.getSlot(FletchingMenu.FEATHER).isActive();
                if (upgrade != null) groove(g, bx + 44, by + 59, 60, 0xFF000000);
                else groove(g, bx + (open ? 12 : 44), by + 59, open ? 92 : 26, 0xFF000000);
                if (upgrade != null) drawTuning(g, bx, by, upgrade);
            } else {
                boolean raw = menu.getSlot(FletchingMenu.CUT_SLOT).hasItem();
                groove(g, bx + (raw ? 12 : 10), by + 59, raw ? 92 : 26, 0xFF000000);
            }
            rects(g, bx + 106, by + 56, ARROW);
            socket(g, bx + 130, by + 49, 26, false);
        } else if (page == FletchingMenu.BLUEPRINTS_TAB) {
            toolRack(g, bx, by);
            g.fill(bx + 6, by + 34, bx + 158, by + 35, 0xFFE6DCC4);
            g.fill(bx + 6, by + 35, bx + 158, by + 36, 0xFF5B3B20);
            for (int i = 0; i < BlueprintShelf.SIZE; i++) {
                int clip = bx + 16 + 25 * i;
                g.fill(clip, by + 32, clip + 4, by + 37, 0xFF9A7A4C);
                g.fill(clip, by + 32, clip + 1, by + 37, 0xFFD8C08A);
            }
            g.fill(bx + 4, by + 89, bx + 160, by + 93, 0xFF7A5230);
            g.fill(bx + 4, by + 89, bx + 160, by + 90, 0xFFC99C64);
            g.fill(bx + 4, by + 93, bx + 160, by + 94, 0xFF3E2814);
        } else if (page == FletchingMenu.INLAYS_TAB) {
            drawInlays(g, bx, by);
        } else if (page == FletchingMenu.QUIVERS_TAB) {
            peg(g, bx + 15, by + 6);
            drawPockets(g, bx, by);
            strap(g, bx, by + 42, 162, 26);
            strap(g, bx, by + 74, 162, 26);
        }
    }

    private void drawTuning(GuiGraphicsExtractor g, int bx, int by, ShaftUpgrade upgrade) {
        var shaft = menu.getSlot(FletchingMenu.SHAFT).getItem();
        smallText(g, label(upgrade.label), bx + 12, by + 82, INK);
        boolean wrong = !shaft.isEmpty() && ShaftUpgrade.forMaterial(shaft) != upgrade;
        var line = wrong ? label("upgrade.wrong_shaft") : label(upgrade.ingredient == Items.REDSTONE ? "upgrade.cost.redstone" : "upgrade.cost");
        smallText(g, line, bx + 12, by + 91, wrong ? 0xFF9B3A22 : 0xFF6A5236);
    }

    private void drawInlays(GuiGraphicsExtractor g, int bx, int by) {
        rects(g, bx + 58, by + 31, DOWN);
        for (var part : VISE) metal(g, bx + part[0], by + part[1], part[2], part[3]);
        rects(g, bx + 104, by + 48, ARROW);
        socket(g, bx + 129, by + 41, 26, false);
        if (menu.hasStorage() && menu.getSlot(FletchingMenu.INLAY_MATERIAL).getItem().isEmpty()) {
            socket(g, bx + 52, by + 10, 18, false);
            var material = menu.inlayMaterial();
            if (!material.isEmpty()) {
                g.fakeItem(material, bx + 53, by + 11);
                g.itemDecorations(font, material, bx + 53, by + 11);
            }
        }
        int x = leftPos + NOTE_X, y = topPos + NOTE_Y, h = noteHeight();
        g.fill(x + 1, y + 1, x + NOTE_W + 1, y + h + 1, 0xFF4B331D);
        g.fill(x, y, x + NOTE_W, y + h, 0xFFEFE3C2);
        g.fill(x, y + h - 1, x + NOTE_W, y + h, 0xFFC8B48A);
        g.fill(x + NOTE_W - 1, y, x + NOTE_W, y + h, 0xFFC8B48A);
        int pin = x + NOTE_W / 2 - 1;
        g.fill(pin, y + 2, pin + 3, y + 5, 0xFFC8352B);
        g.fill(pin + 2, y + 2, pin + 3, y + 5, 0xFF7D1D17);
        g.fill(pin, y + 4, pin + 3, y + 5, 0xFF7D1D17);
        smallText(g, label("note.batch"), x + 4, y + h - 9, 0xFF7A6440);
    }

    private int noteHeight() { return 8 + FletchingMenu.SUPPLIES.size() * NOTE_ROW + 11; }

    private void drawPockets(GuiGraphicsExtractor g, int bx, int by) {
        var quiver = menu.quiver();
        boolean holding = Quiver.isQuiver(quiver);
        if (holding && Quiver.slots(quiver) == 8) {
            var pose = g.pose();
            pose.pushMatrix();
            pose.translate(bx + 32, by + 9);
            pose.scale(2f / 3f);
            new QuiverPreview(Quiver.Preview.of(quiver)).draw(g, font, 0, 0);
            pose.popMatrix();
            return;
        }
        int count = holding ? Quiver.slots(quiver) : 4;
        int gap = count == 1 ? 0 : count == 2 ? 8 : 3, size = InventorySlotSprite.POCKET_SIZE;
        int total = count * size + (count - 1) * gap, left = bx + 34 + (124 - total) / 2, top = by + 7;
        var preview = holding ? Quiver.Preview.of(quiver) : null;
        for (int i = 0; i < count; i++) {
            int px = left + i * (size + gap);
            boolean selected = preview != null && i == preview.selected();
            InventorySlotSprite.drawPocket(g, px, top, selected);
            if (preview == null) {
                g.fill(px, top, px + size, top + size, 0xA6B8935A);
                continue;
            }
            var stack = i < preview.pockets().size() ? preview.pockets().get(i) : ItemStack.EMPTY;
            if (!stack.isEmpty()) {
                g.fakeItem(stack, px + InventorySlotSprite.ITEM_INSET, top + InventorySlotSprite.ITEM_INSET);
                g.itemDecorations(font, stack, px + InventorySlotSprite.ITEM_INSET, top + InventorySlotSprite.ITEM_INSET);
            }
            if (!selected) InventorySlotSprite.shadePocket(g, px, top);
        }
    }

    private void drawSockets(GuiGraphicsExtractor g, int x, int y) {
        boolean blink = System.currentTimeMillis() / 500 % 2 == 0;
        for (Slot slot : menu.slots) {
            if (!slot.isActive() || slot.index >= 4 && slot.index < FletchingMenu.HOLDER) continue;
            if (slot.index == FletchingMenu.OUTPUT || slot.index == FletchingMenu.INLAY_OUTPUT) continue;
            int left = x + slot.x, top = y + slot.y;
            int toolIndex = slot.index - FletchingMenu.FIRST_TOOL;
            boolean need = false;
            if (toolIndex >= 0 && toolIndex < BenchTool.values().length) {
                var tool = BenchTool.values()[toolIndex];
                need = blink && menu.needsTool(tool) && !menu.toolReady(tool);
            }
            socket(g, left - 1, top - 1, 18, need);
            if (slot.hasItem()) continue;
            if (slot.index == FletchingMenu.PATTERN_SLOT && drawStoredPattern(g, left, top)) continue;
            var tuning = menu.tuning();
            if (slot.index == FletchingMenu.SHAFT && tuning != null) {
                ghost(g, new ItemStack(ArrowParts.of(tuning.body, Items.AIR, false).item), left, top, 4);
                continue;
            }
            if (slot.index == FletchingMenu.UPGRADE_SLOT && menu.upgradeOption() != null) {
                ghost(g, new ItemStack(menu.upgradeOption().ingredient), left, top, ShaftUpgrade.INGREDIENT_COUNT);
                continue;
            }
            var choices = WorkbenchGuide.examples(menu, slot);
            if (!choices.isEmpty()) ghost(g, cycle(choices).getDefaultInstance(), left, top, 1);
        }
    }

    /** With storage the empty pattern socket shows the stored pattern picked with the arrows, marked by a barrel. */
    private boolean drawStoredPattern(GuiGraphicsExtractor g, int left, int top) {
        var stored = menu.storedPatterns();
        if (stored.isEmpty()) return false;
        var pattern = menu.selectedPattern();
        if (pattern != null) g.fakeItem(pattern.getDefaultInstance(), left, top);
        else {
            g.fakeItem(cycle(stored).getDefaultInstance(), left, top);
            g.fill(left, top, left + 16, top + 16, 0xB38A6340);
        }
        scaledItem(g, Items.BARREL.getDefaultInstance(), left + 10, top + 10, 7 / 16f);
        return true;
    }
}
