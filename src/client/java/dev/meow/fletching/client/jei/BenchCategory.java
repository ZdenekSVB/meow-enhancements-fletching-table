package dev.meow.fletching.client.jei;

import dev.meow.fletching.BenchRecipes;
import dev.meow.fletching.BenchRecipes.Page;
import dev.meow.fletching.BenchRecipes.Role;
import dev.meow.fletching.MeowFletching;
import java.util.ArrayList;
import mezz.jei.api.gui.builder.IIngredientAcceptor;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;

/**
 * One page of table work. The layout follows the table: tools and the pattern on the rack above,
 * head, shaft and flight on the groove below, the result to the right.
 */
final class BenchCategory extends AbstractRecipeCategory<BenchRecipes.View> {
    static final int WIDTH = 150, HEIGHT = 66;
    private static final int RACK = 0, GROOVE = 24, NOTE = 46, SLOT = 18;
    private final Page page;

    BenchCategory(IRecipeType<BenchRecipes.View> type, Page page, IGuiHelper gui) {
        super(type, Component.translatable("meow_fletching.jei." + page.id()), gui.createDrawableItemLike(icon(page)), WIDTH, HEIGHT);
        this.page = page;
    }

    private static ItemLike icon(Page page) {
        return switch (page) {
            case PARTS -> MeowFletching.FLINT_POINT;
            case AMMO -> Blocks.FLETCHING_TABLE;
            case TUNING -> MeowFletching.EMBER_PATTERN;
            case INLAYS -> Items.AMETHYST_SHARD;
            case GRINDSTONE -> Blocks.GRINDSTONE;
        };
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, BenchRecipes.View view, IFocusGroup focuses) {
        var linked = new ArrayList<IIngredientAcceptor<?>>();
        for (var entry : view.slots().entrySet()) {
            var role = entry.getKey();
            var slot = entry.getValue();
            var jeiRole = role.output() ? RecipeIngredientRole.OUTPUT : RecipeIngredientRole.INPUT;
            var built = builder.addSlot(jeiRole, x(role), y(role)).addItemStacks(slot.stacks()).setStandardSlotBackground();
            if (role.kept()) {
                String key = role == Role.PATTERN ? "meow_fletching.jei.kept.pattern" : "meow_fletching.jei.kept.tool";
                built.addRichTooltipCallback((shown, tooltip) -> tooltip.add(Component.translatable(key).withStyle(ChatFormatting.GRAY)));
            }
            if (slot.linked() && slot.stacks().size() > 1) linked.add(built);
        }
        if (linked.size() > 1) builder.createFocusLink(linked);
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, BenchRecipes.View view, IFocusGroup focuses) {
        builder.addRecipeArrowWidget().setPosition(page == Page.GRINDSTONE ? 22 : 62, GROOVE + 1);
        var note = note(view);
        if (note != null) builder.addText(note, WIDTH, HEIGHT - NOTE).setPosition(0, NOTE).setColor(0xFF404040);
    }

    private Component note(BenchRecipes.View view) {
        return switch (page) {
            case TUNING -> Component.translatable("meow_fletching.jei.levels", view.levels());
            case INLAYS -> Component.translatable("meow_fletching.jei.inlay_plan");
            case GRINDSTONE -> Component.translatable("meow_fletching.jei.grindstone.note");
            case AMMO -> view.name().startsWith("vane/") ? Component.translatable("meow_fletching.jei.vane") : null;
            case PARTS -> null;
        };
    }

    @Override
    public Identifier getIdentifier(BenchRecipes.View view) {
        return Identifier.fromNamespaceAndPath(MeowFletching.ID, page.id() + "/" + view.name());
    }

    private int x(Role role) {
        if (page == Page.GRINDSTONE) {
            return switch (role) {
                case OUTPUT -> 56;
                case OUTPUT_TIP -> 56 + SLOT;
                case OUTPUT_FLIGHT -> 56 + 2 * SLOT;
                default -> 0;
            };
        }
        return switch (role) {
            case PICK, TIP -> 0;
            case AXE, BASE -> SLOT;
            case BLADE, FLIGHT, INGREDIENT -> 2 * SLOT;
            case PATTERN -> 3 * SLOT + 8;
            case OUTPUT, OUTPUT_TIP, OUTPUT_FLIGHT -> 96;
        };
    }

    private static int y(Role role) {
        return switch (role) {
            case PICK, AXE, BLADE, PATTERN -> RACK;
            default -> GROOVE;
        };
    }
}
