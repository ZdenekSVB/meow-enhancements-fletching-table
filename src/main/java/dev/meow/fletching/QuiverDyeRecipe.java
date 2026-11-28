package dev.meow.fletching;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public final class QuiverDyeRecipe extends CustomRecipe {
    private static final QuiverDyeRecipe INSTANCE = new QuiverDyeRecipe();
    public static final RecipeSerializer<QuiverDyeRecipe> SERIALIZER =
        new RecipeSerializer<>(MapCodec.unit(INSTANCE), StreamCodec.unit(INSTANCE));

    @Override public RecipeSerializer<QuiverDyeRecipe> getSerializer() { return SERIALIZER; }
    @Override public boolean matches(CraftingInput input, Level level) { return !assemble(input).isEmpty(); }

    @Override public ItemStack assemble(CraftingInput input) {
        if (input.ingredientCount() < 2 || input.ingredientCount() > 5) return ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            var quiver = input.getItem(i);
            if (!Quiver.isQuiver(quiver)) continue;
            int dyes = 0;
            var paint = quiver.getOrDefault(MeowFletching.QUIVER_PAINT, QuiverPaint.EMPTY);
            for (var part : QuiverPaint.Part.values()) {
                int x = i % input.width() + part.dx, y = i / input.width() + part.dy;
                if (x < 0 || x >= input.width() || y < 0 || y >= input.height()) continue;
                var dye = input.getItem(x, y).get(DataComponents.DYE);
                if (dye != null) {
                    paint = paint.apply(part, dye);
                    dyes++;
                }
            }
            if (dyes != input.ingredientCount() - 1) return ItemStack.EMPTY;
            var result = quiver.copyWithCount(1);
            result.set(MeowFletching.QUIVER_PAINT, paint);
            return result;
        }
        return ItemStack.EMPTY;
    }
}
