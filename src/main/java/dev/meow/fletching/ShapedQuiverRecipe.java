package dev.meow.fletching;

import java.util.List;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.level.Level;

interface ShapedQuiverRecipe extends CraftingRecipe {
    ShapedRecipe shape();

    @Override default CraftingBookCategory category() { return shape().category(); }
    @Override default String group() { return shape().group(); }
    @Override default boolean showNotification() { return shape().showNotification(); }
    @Override default PlacementInfo placementInfo() { return shape().placementInfo(); }
    @Override default List<RecipeDisplay> display() { return shape().display(); }

    @Override
    default boolean matches(CraftingInput input, Level level) {
        return shape().matches(input, level) && !assemble(input).isEmpty();
    }
}
