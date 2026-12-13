package dev.meow.fletching;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * Keeps JEI's runtime for the client test, so it can open the recipe screen that JEI Trades fills. All JEI types stay in
 * this class: the client test calls it only when JEI is present, so it still loads without JEI.
 */
public final class JeiCatcher implements IModPlugin {
    private static volatile IJeiRuntime runtime;

    public static boolean ready() {
        return runtime != null;
    }

    /** Opens JEI's recipe screen for everything that gives this item. */
    public static void showRecipesFor(ItemStack output) {
        var focus = runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, output);
        runtime.getRecipesGui().show(focus);
    }

    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath("meow_fletching_test", "jei_catcher");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
    }
}
