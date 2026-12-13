package dev.meow.fletching;

import dev.meow.fletching.BenchRecipes.Page;
import dev.meow.fletching.BenchRecipes.Role;
import java.util.ArrayList;
import java.util.HashSet;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import static dev.meow.fletching.FletchingMenu.*;

/** Every recipe a recipe viewer shows must work on a real table with exactly the stacks it shows. */
public final class BenchRecipesTest {
    @GameTest
    public void recipeViewsMatchTheTable(GameTestHelper test) {
        // Creative pays no levels and keeps no refund, the same as the example outputs.
        var player = test.makeMockPlayer(GameType.CREATIVE);
        player.getAbilities().instabuild = true;
        var menu = FletchingGameTest.equipped(test, player);
        var views = BenchRecipes.all();
        var names = new HashSet<String>();
        for (var page : Page.values()) {
            test.assertTrue(views.stream().anyMatch(view -> view.page() == page), "Page " + page + " has recipes");
        }
        int checked = 0;
        for (var view : views) {
            String name = view.page().id() + "/" + view.name();
            test.assertTrue(names.add(name), "Recipe ids are unique: " + name);
            test.assertTrue(view.slot(Role.OUTPUT) != null, name + " has a result");
            for (var slot : view.slots().values()) {
                test.assertFalse(slot.stacks().isEmpty(), name + " fills every slot it shows");
                if (slot.linked()) test.assertTrue(slot.stacks().size() == view.variants(), name + " links lists of one length");
            }
            for (int variant = 0; variant < view.variants(); variant++) {
                var expected = new ArrayList<ItemStack>();
                for (var role : new Role[]{Role.OUTPUT, Role.OUTPUT_TIP, Role.OUTPUT_FLIGHT}) {
                    if (view.slot(role) != null) expected.add(view.at(role, variant));
                }
                var actual = view.page() == Page.GRINDSTONE ? ArrowGrindstone.salvage(view.at(Role.BASE, variant))
                    : java.util.List.of(craft(test, player, menu, view, variant));
                test.assertTrue(expected.size() == actual.size(), name + " #" + variant + " gives " + actual.size() + " stacks");
                for (int i = 0; i < expected.size(); i++) {
                    test.assertTrue(ItemStack.matches(expected.get(i), actual.get(i)),
                        name + " #" + variant + " shows " + expected.get(i) + " but the table makes " + actual.get(i)
                            + " (tuning " + menu.tuning() + ", infinite " + player.hasInfiniteMaterials() + ")");
                }
                checked++;
            }
        }
        test.assertTrue(checked > 500, "Checked " + checked + " variants");
        test.succeed();
    }

    /** Lays one variant on an empty table, with only the tools and pattern the recipe shows. */
    private static ItemStack craft(GameTestHelper test, net.minecraft.world.entity.player.Player player, FletchingMenu menu,
                                   BenchRecipes.View view, int variant) {
        int[] clear = {TIP, SHAFT, FEATHER, UPGRADE_SLOT, INLAY_ARROW, INLAY_MATERIAL, CUT_SLOT, PATTERN_SLOT,
            FIRST_TOOL, FIRST_TOOL + 1, FIRST_TOOL + 2};
        for (int slot : clear) menu.getSlot(slot).set(ItemStack.EMPTY);
        for (int i = 0; i < SUPPLIES.size(); i++) menu.getSlot(FIRST_SUPPLY + i).set(ItemStack.EMPTY);
        var page = view.page();
        menu.clickMenuButton(player, switch (page) {
            case PARTS -> PARTS_TAB;
            case INLAYS -> INLAYS_TAB;
            default -> ARROWS_TAB;
        });
        tool(menu, view, variant, Role.PICK, BenchTool.PICK);
        tool(menu, view, variant, Role.BLADE, BenchTool.BLADE);
        tool(menu, view, variant, Role.AXE, BenchTool.AXE);
        put(menu, PATTERN_SLOT, view.at(Role.PATTERN, variant));
        switch (page) {
            case PARTS -> {
                put(menu, CUT_SLOT, view.at(Role.BASE, variant));
                var pattern = view.at(Role.PATTERN, variant);
                if (!pattern.isEmpty()) {
                    var shape = pattern.is(MeowFletching.BARBED_PATTERN) ? HeadShape.BARBED : HeadShape.PIERCING;
                    test.assertTrue(menu.clickMenuButton(player, FIRST_SHAPE + shape.ordinal()), view.name() + " can pick its shape");
                }
            }
            case AMMO -> {
                put(menu, TIP, view.at(Role.TIP, variant));
                put(menu, SHAFT, view.at(Role.BASE, variant));
                put(menu, FEATHER, view.at(Role.FLIGHT, variant));
            }
            case TUNING -> {
                put(menu, SHAFT, view.at(Role.BASE, variant));
                put(menu, UPGRADE_SLOT, view.at(Role.INGREDIENT, variant));
            }
            case INLAYS -> {
                put(menu, INLAY_ARROW, view.at(Role.BASE, variant));
                put(menu, INLAY_MATERIAL, view.at(Role.INGREDIENT, variant));
            }
            case GRINDSTONE -> throw new IllegalStateException("The grindstone works outside the table");
        }
        menu.broadcastChanges();
        return menu.getSlot(page == Page.INLAYS ? INLAY_OUTPUT : OUTPUT).getItem().copy();
    }

    private static void tool(FletchingMenu menu, BenchRecipes.View view, int variant, Role role, BenchTool tool) {
        put(menu, FIRST_TOOL + tool.ordinal(), view.at(role, variant));
    }

    private static void put(FletchingMenu menu, int slot, ItemStack stack) {
        if (!stack.isEmpty()) menu.getSlot(slot).set(stack.copy());
    }
}
