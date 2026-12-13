package dev.meow.fletching.client.jei;

import dev.meow.fletching.BenchRecipes;
import dev.meow.fletching.BenchRecipes.Page;
import dev.meow.fletching.MeowFletching;
import dev.meow.fletching.client.FletchingScreen;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/**
 * Shows the fletching table's work in JEI. JEI finds this class through the {@code jei_mod_plugin}
 * entrypoint, so without JEI it never loads. Quiver crafting recipes need nothing here: they are
 * ordinary shaped crafting recipes and JEI lists them on its own.
 */
public final class FletchingJeiPlugin implements IModPlugin {
    private static final Map<Page, IRecipeType<BenchRecipes.View>> TYPES = new EnumMap<>(Page.class);
    static {
        for (var page : Page.values()) TYPES.put(page, IRecipeType.create(MeowFletching.ID, page.id(), BenchRecipes.View.class));
    }

    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(MeowFletching.ID, "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        for (var page : Page.values()) registration.addRecipeCategories(new BenchCategory(TYPES.get(page), page, gui));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var all = BenchRecipes.all();
        for (var page : Page.values()) {
            registration.addRecipes(TYPES.get(page), all.stream().filter(view -> view.page() == page).toList());
        }
        info(registration, "fletching_table", Blocks.FLETCHING_TABLE.asItem());
        info(registration, "plan", MeowFletching.STORAGE_PLAN, MeowFletching.INLAY_PLAN, MeowFletching.QUIVER_PLAN);
        info(registration, "quiver", MeowFletching.QUIVER, MeowFletching.COPPER_QUIVER, MeowFletching.GOLD_QUIVER,
            MeowFletching.EMERALD_QUIVER, MeowFletching.ECHO_QUIVER);
        info(registration, "pattern.barbed", MeowFletching.BARBED_PATTERN);
        info(registration, "pattern.piercing", MeowFletching.PIERCING_PATTERN);
        info(registration, "pattern.ember", MeowFletching.EMBER_PATTERN);
        info(registration, "pattern.rift", MeowFletching.RIFT_PATTERN);
        info(registration, "pattern.crosswind", MeowFletching.CROSSWIND_PATTERN);
    }

    private static void info(IRecipeRegistration registration, String key, Item... items) {
        List<ItemStack> stacks = java.util.Arrays.stream(items).map(ItemStack::new).toList();
        registration.addItemStackInfo(stacks, Component.translatable("meow_fletching.jei.info." + key));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (var page : Page.values()) {
            registration.addCraftingStation(TYPES.get(page), page == Page.GRINDSTONE ? Blocks.GRINDSTONE : Blocks.FLETCHING_TABLE);
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(FletchingScreen.class, new IGuiContainerHandler<FletchingScreen>() {
            @Override public List<Rect2i> getGuiExtraAreas(FletchingScreen screen) { return screen.extraAreas(); }
        });
    }
}
