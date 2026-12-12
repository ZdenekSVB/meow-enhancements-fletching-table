package dev.meow.fletching;

import java.util.Map;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

public record SewQuiverRecipe(ShapedRecipe shape) implements ShapedQuiverRecipe {
    public static final RecipeSerializer<SewQuiverRecipe> SERIALIZER = new RecipeSerializer<>(
        ShapedRecipe.MAP_CODEC.xmap(SewQuiverRecipe::new, SewQuiverRecipe::shape),
        ShapedRecipe.STREAM_CODEC.map(SewQuiverRecipe::new, SewQuiverRecipe::shape));

    @Override public RecipeSerializer<SewQuiverRecipe> getSerializer() { return SERIALIZER; }

    @Override public ItemStack assemble(CraftingInput input) {
        var bundle = input.getItem(1, 1);
        var contents = bundle.get(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS);
        if (contents == null || !contents.isEmpty()) return ItemStack.EMPTY;
        var quiver = shape.assemble(input);
        for (var color : DyeColor.VALUES) {
            if (!bundle.is(Items.DYED_BUNDLE.pick(color))) continue;
            int rgb = net.minecraft.util.CommonColors.TEXTURE_TINT_COLORS.pick(color) & 0xffffff;
            quiver.set(MeowFletching.QUIVER_PAINT, new QuiverPaint(Map.of(QuiverPaint.Part.UPPER, rgb, QuiverPaint.Part.LOWER, rgb)));
            break;
        }
        return quiver;
    }
}
