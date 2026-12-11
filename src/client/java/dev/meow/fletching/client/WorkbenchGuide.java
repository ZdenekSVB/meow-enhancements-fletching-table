package dev.meow.fletching.client;

import dev.meow.fletching.BenchTool;
import dev.meow.fletching.BlueprintShelf;
import dev.meow.fletching.FletchingMenu;
import dev.meow.fletching.MeowFletching;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Example materials are checked against the live slot, including its installed patterns. */
final class WorkbenchGuide {
    private static final List<Item> BASES = List.of(Items.STICK, Items.FLINT, Items.FEATHER, Items.ARROW,
        Items.BONE, Items.BAMBOO, Items.BLAZE_ROD, Items.BREEZE_ROD, Items.END_ROD, Items.LIGHTNING_ROD.weathering().unaffected(),
        MeowFletching.WOODEN, Items.IRON_INGOT, Items.DIAMOND, Items.NETHERITE_INGOT);
    private static final List<Item> TIPS = List.of(MeowFletching.FLINT_POINT, Items.FLINT, MeowFletching.PIERCING_POINT,
        MeowFletching.BARBED_POINT, Items.IRON_INGOT, Items.DIAMOND, Items.NETHERITE_INGOT);
    private static final List<Item> FLIGHTS = List.of(MeowFletching.FLETCHING, Items.FEATHER, MeowFletching.BOOSTED_FLETCHING, MeowFletching.WIND_FEATHER, MeowFletching.CURRENT_FLETCHING,
        MeowFletching.BLAZE_VANE, MeowFletching.MAGMA_VANE, MeowFletching.CHORUS_VANE, MeowFletching.PHANTOM_VANE, MeowFletching.SHULKER_VANE);
    private static final List<Item> QUIVERS = List.of(MeowFletching.QUIVER, MeowFletching.COPPER_QUIVER,
        MeowFletching.GOLD_QUIVER, MeowFletching.EMERALD_QUIVER, MeowFletching.ECHO_QUIVER);
    private static final List<Item> MATERIALS = List.of(Items.AMETHYST_SHARD, Items.RESIN_CLUMP, Items.ECHO_SHARD,
        Items.SLIME_BALL, Items.PRISMARINE_SHARD, Items.QUARTZ);

    /** Tool sockets cycle every tier that works there; the pickaxe narrows to the tiers that can shape the inserted head. */
    private static final List<Item> PICKAXES = List.of(Items.STONE_PICKAXE, Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE);
    private static final List<Item> SWORDS = List.of(Items.WOODEN_SWORD, Items.STONE_SWORD, Items.IRON_SWORD, Items.DIAMOND_SWORD, Items.NETHERITE_SWORD);
    private static final List<Item> AXES = List.of(Items.WOODEN_AXE, Items.STONE_AXE, Items.IRON_AXE, Items.DIAMOND_AXE, Items.NETHERITE_AXE);

    static List<Item> examples(FletchingMenu menu, Slot slot) {
        List<Item> items = switch (slot.index) {
            case 0 -> TIPS;
            case 1 -> BASES;
            case 2 -> FLIGHTS;
            case FletchingMenu.HOLDER -> QUIVERS;
            case FletchingMenu.UPGRADE_SLOT -> menu.upgradeOption() == null ? List.of() : List.of(menu.upgradeOption().ingredient);
            default -> {
                if (slot.index == FletchingMenu.PATTERN_SLOT)
                    yield java.util.stream.IntStream.range(0, BlueprintShelf.SIZE).mapToObj(BlueprintShelf::pattern).toList();
                if (slot.index == FletchingMenu.INSTALL_SLOT)
                    yield menu.lockedUpgrade() == 0 ? List.of() : List.of(BlueprintShelf.plan(menu.lockedUpgrade()));
                if (slot.index == FletchingMenu.INLAY_ARROW) yield List.of(Items.ARROW, MeowFletching.BARBED, MeowFletching.PIERCING);
                if (slot.index == FletchingMenu.INLAY_MATERIAL) yield MATERIALS;
                if (slot.index == FletchingMenu.INLAY_OUTPUT) yield List.of();
                if (slot.index == FletchingMenu.CUT_SLOT) yield List.of(Items.FLINT, Items.FEATHER, Items.STICK, MeowFletching.WIND_FEATHER, MeowFletching.BLAZE_FEATHER, MeowFletching.CHORUS_FEATHER, Items.IRON_INGOT, Items.DIAMOND, Items.NETHERITE_INGOT);
                if (slot.index >= FletchingMenu.FIRST_TOOL && slot.index < FletchingMenu.FIRST_SUPPLY) {
                    var tool = BenchTool.values()[slot.index - FletchingMenu.FIRST_TOOL];
                    var head = menu.headMaterial();
                    if (tool == BenchTool.PICK && head != null)
                        yield PICKAXES.stream().filter(pick -> BenchTool.canShape(pick.getDefaultInstance(), head)).toList();
                    yield switch (tool) { case PICK -> PICKAXES; case BLADE -> SWORDS; case AXE -> AXES; };
                }
                if (slot.index >= FletchingMenu.FIRST_SUPPLY && slot.index < FletchingMenu.FIRST_SUPPLY + FletchingMenu.SUPPLIES.size())
                    yield List.of(FletchingMenu.SUPPLIES.get(slot.index - FletchingMenu.FIRST_SUPPLY));
                int pattern = slot.index - FletchingMenu.FIRST_PATTERN_SLOT;
                yield pattern >= 0 && pattern < BlueprintShelf.SIZE ? List.of(BlueprintShelf.pattern(pattern)) : List.of();
            }
        };
        return items.stream().filter(item -> slot.mayPlace(item.getDefaultInstance())).toList();
    }

    static Component title(int slot) {
        String key = switch (slot) {
            case 0 -> "tip";
            case 1 -> "start";
            case 2 -> "flight";
            case FletchingMenu.HOLDER -> "quiver";
            case FletchingMenu.UPGRADE_SLOT -> "cost";
            default -> slot == FletchingMenu.INSTALL_SLOT ? "plan" : slot == FletchingMenu.CUT_SLOT ? "raw" : slot >= FletchingMenu.FIRST_TOOL && slot < FletchingMenu.FIRST_SUPPLY ? "tool" : slot >= FletchingMenu.FIRST_SUPPLY ? "supply" : slot == FletchingMenu.INLAY_ARROW ? "arrow" : slot == FletchingMenu.INLAY_MATERIAL ? "inlay" : "pattern";
        };
        return Component.translatable("meow_fletching.guide." + key);
    }

    static void mark(GuiGraphicsExtractor g, int x, int y, boolean occupied, boolean hovering) {
        int ink = hovering ? 0xFF49301E : occupied ? 0xFF735334 : 0xFF98754F;
        // Opposing pencil corners stay on the wood grain. An item obscures neither corner.
        for (int i : new int[]{0, 1}) {
            int a = x - 2 + 19 * i, b = y - 2 + 19 * i, step = i == 0 ? 1 : -1;
            g.fill(Math.min(a, a + step * 5), b, Math.max(a, a + step * 5) + 1, b + 1, ink);
            g.fill(a, Math.min(b, b + step * 5), a + 1, Math.max(b, b + step * 5) + 1, ink);
        }
    }

    static void card(GuiGraphicsExtractor g, Font font, Slot slot, List<Item> choices, int x, int y, int screenWidth, int screenHeight) {
        var title = title(slot.index);
        int count = Math.min(4, choices.size());
        int width = Math.max(font.width(title) + 12, count * 17 + 9), height = 33;
        x = Math.clamp(x + 13, 2, screenWidth - width - 2);
        y = Math.clamp(y - height - 4, 2, screenHeight - height - 2);
        g.fill(x + 1, y + 2, x + width + 1, y + height + 2, 0x8053402C);
        g.fill(x, y, x + width, y + height, 0xFF614831);
        g.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFFEDDBB5);
        g.fill(x + 3, y + 2, x + width - 3, y + 3, 0xFFFFEDC9);
        g.text(font, title, x + 5, y + 5, 0xFF523E2E, false);
        for (int i = 0; i < count; i++) g.fakeItem(choices.get(i).getDefaultInstance(), x + 4 + 17 * i, y + 15);
    }
}
