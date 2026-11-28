package dev.meow.fletching;

import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.level.Level;

public record QuiverUpgradeRecipe(ShapedRecipe shape) implements CraftingRecipe {
    public static final RecipeSerializer<QuiverUpgradeRecipe> SERIALIZER = new RecipeSerializer<>(
        ShapedRecipe.MAP_CODEC.xmap(QuiverUpgradeRecipe::new, QuiverUpgradeRecipe::shape),
        ShapedRecipe.STREAM_CODEC.map(QuiverUpgradeRecipe::new, QuiverUpgradeRecipe::shape));

    @Override public RecipeSerializer<QuiverUpgradeRecipe> getSerializer() { return SERIALIZER; }
    @Override public CraftingBookCategory category() { return shape.category(); }
    @Override public String group() { return shape.group(); }
    @Override public boolean showNotification() { return shape.showNotification(); }
    @Override public PlacementInfo placementInfo() { return shape.placementInfo(); }
    @Override public List<RecipeDisplay> display() { return shape.display(); }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return shape.matches(input, level) && !assemble(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack primary = ItemStack.EMPTY;
        ItemStack secondary = ItemStack.EMPTY;
        for (ItemStack stack : input.items()) {
            if (!Quiver.isQuiver(stack)) continue;
            if (primary.isEmpty()) primary = stack;
            else if (secondary.isEmpty()) secondary = stack;
            else return ItemStack.EMPTY;
        }
        if (primary.isEmpty()) return ItemStack.EMPTY;
        // Keep the loaded quiver's settings if its partner is empty. Otherwise the left wins.
        if (contents(primary).equals(ItemContainerContents.EMPTY) && !secondary.isEmpty()
            && !contents(secondary).equals(ItemContainerContents.EMPTY)) {
            ItemStack swap = primary;
            primary = secondary;
            secondary = swap;
        }
        ItemStack result = primary.transmuteCopy(shape.assemble(input).getItem(), 1);
        var original = Quiver.contents(primary);
        var extra = Quiver.contents(secondary);
        int originalLayout = Quiver.slots(primary);
        var retained = NonNullList.withSize(Quiver.POCKETS, ItemStack.EMPTY);
        for (int i = 0; i < originalLayout; i++) retained.set(i, original.get(i));
        if (insertAll(retained, originalLayout, Quiver.totalCapacity(result) / originalLayout, extra)) {
            Quiver.store(result, retained);
            return result;
        }

        // Two quivers may fit only after merging matching half-full pockets.
        var selected = original.get(Quiver.selection(primary));
        for (int layout : Quiver.LAYOUTS) {
            if (layout < originalLayout) continue;
            var pockets = NonNullList.withSize(Quiver.POCKETS, ItemStack.EMPTY);
            int capacity = Quiver.totalCapacity(result) / layout;
            if (!insertAll(pockets, layout, capacity, original) || !insertAll(pockets, layout, capacity, extra)) continue;
            result.set(MeowFletching.COMPARTMENTS, layout);
            for (int i = 0; i < layout; i++) {
                if (ItemStack.isSameItemSameComponents(selected, pockets.get(i))) {
                    result.set(MeowFletching.POCKET, i);
                    break;
                }
            }
            Quiver.store(result, pockets);
            return result;
        }
        return ItemStack.EMPTY;
    }

    private static boolean insertAll(List<ItemStack> pockets, int layout, int capacity, List<ItemStack> stacks) {
        for (var stack : stacks) {
            if (!Quiver.insertInto(pockets, layout, capacity, stack)) return false;
        }
        return true;
    }

    private static ItemContainerContents contents(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
    }
}
