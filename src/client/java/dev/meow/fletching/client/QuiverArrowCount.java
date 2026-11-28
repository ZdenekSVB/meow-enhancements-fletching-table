package dev.meow.fletching.client;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

public record QuiverArrowCount() implements RangeSelectItemModelProperty {
    public static final MapCodec<QuiverArrowCount> CODEC = MapCodec.unit(new QuiverArrowCount());

    @Override
    public float get(ItemStack stack, ClientLevel level, ItemOwner owner, int seed) {
        var contents = stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        int total = 0;
        for (var pocket : contents.nonEmptyItems()) total += pocket.count();
        return total;
    }

    @Override
    public MapCodec<QuiverArrowCount> type() {
        return CODEC;
    }
}
