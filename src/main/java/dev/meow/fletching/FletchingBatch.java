package dev.meow.fletching;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public record FletchingBatch(int bases, int tips, int feathers, Item product, int count) {
    public static final int PIECES = 4;

    public ItemStack result() {
        return new ItemStack(product, count);
    }

    public static boolean isTip(ItemStack stack) {
        return stack.isOf(Items.FLINT) || stack.isOf(MeowFletching.FLINT_POINT);
    }

    public static boolean isFeather(ItemStack stack) {
        return stack.isOf(Items.FEATHER) || stack.isOf(MeowFletching.FLETCHING);
    }

    public static FletchingBatch match(ItemStack base, ItemStack tip, ItemStack feather) {
        if ((!tip.isEmpty() && !isTip(tip)) || (!feather.isEmpty() && !isFeather(feather))) return null;

        boolean rawTip = tip.isOf(Items.FLINT);
        boolean rawFeather = feather.isOf(Items.FEATHER);
        if (base.isEmpty()) {
            if (rawTip && feather.isEmpty()) return new FletchingBatch(0, 1, 0, MeowFletching.FLINT_POINT, PIECES);
            if (rawFeather && tip.isEmpty()) return new FletchingBatch(0, 0, 1, MeowFletching.FLETCHING, PIECES);
            return null;
        }

        boolean stick = base.isOf(Items.STICK);
        ArrowParts existing = stick ? ArrowParts.WOOD : ArrowParts.incomplete(base);
        if (existing == null) return null;
        boolean addTip = !tip.isEmpty();
        boolean addFeather = !feather.isEmpty();
        if (!stick && !addTip && !addFeather) return null;
        if ((existing.tipped && addTip) || (existing.feathered && addFeather)) return null;

        // A whole material supplies four pieces. Prepared parts are charged one per arrow.
        int batch = stick || rawTip || rawFeather ? PIECES : 1;
        int bases = stick ? 1 : batch;
        int tips = addTip ? (rawTip ? 1 : batch) : 0;
        int feathers = addFeather ? (rawFeather ? 1 : batch) : 0;
        if (base.getCount() < bases || tip.getCount() < tips || feather.getCount() < feathers) return null;

        Item product = ArrowParts.of(existing.tipped || addTip, existing.feathered || addFeather).item;
        int count = stick && rawTip && rawFeather ? 6 : batch;
        return new FletchingBatch(bases, tips, feathers, product, count);
    }
}
