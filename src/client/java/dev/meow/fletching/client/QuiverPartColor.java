package dev.meow.fletching.client;

import com.mojang.serialization.MapCodec;
import dev.meow.fletching.MeowFletching;
import dev.meow.fletching.QuiverPaint;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public record QuiverPartColor(QuiverPaint.Part part) implements ItemTintSource, ConditionalItemModelProperty {
    public static final MapCodec<QuiverPartColor> CODEC = QuiverPaint.Part.CODEC.fieldOf("part")
        .xmap(QuiverPartColor::new, QuiverPartColor::part);

    @Override public MapCodec<QuiverPartColor> type() { return CODEC; }

    @Override public boolean get(ItemStack stack, ClientLevel level, LivingEntity entity, int seed, ItemDisplayContext context) {
        return stack.getOrDefault(MeowFletching.QUIVER_PAINT, QuiverPaint.EMPTY).colors().containsKey(part);
    }

    @Override public int calculate(ItemStack stack, ClientLevel level, LivingEntity entity) {
        return ARGB.opaque(stack.getOrDefault(MeowFletching.QUIVER_PAINT, QuiverPaint.EMPTY).colors().getOrDefault(part, 0xffffff));
    }
}
