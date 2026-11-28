package dev.meow.fletching;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public record FletchingBatch(int bases, int tips, int feathers, Item product, int count) {
    public static final int PIECES = 4;

    public ItemStack result() {
        return new ItemStack(product, count);
    }

    public static boolean isTip(ItemStack stack) {
        Item item = stack.getItem();
        return item == Items.FLINT || item == Items.IRON_INGOT || item == MeowFletching.FLINT_POINT
            || item == MeowFletching.PIERCING_POINT || item == MeowFletching.BARBED_POINT;
    }

    public static boolean isFeather(ItemStack stack) {
        return (stack.getItem() == Items.FEATHER) || (stack.getItem() == MeowFletching.FLETCHING);
    }

    public static FletchingBatch match(ItemStack base, ItemStack tip, ItemStack feather) {
        if ((!tip.isEmpty() && !isTip(tip)) || (!feather.isEmpty() && !isFeather(feather))) return null;

        boolean iron = tip.getItem() == Items.IRON_INGOT;
        boolean rawTip = tip.getItem() == Items.FLINT || iron;
        Item point = rawTip ? (iron ? MeowFletching.PIERCING_POINT : MeowFletching.FLINT_POINT) : tip.getItem();
        boolean rawFeather = (feather.getItem() == Items.FEATHER);
        if (base.isEmpty()) {
            if (rawTip && feather.isEmpty()) return new FletchingBatch(0, 1, 0, point, PIECES);
            if (point == MeowFletching.FLINT_POINT && feather.isEmpty())
                return new FletchingBatch(0, 1, 0, MeowFletching.BARBED_POINT, 1);
            if (rawFeather && tip.isEmpty()) return new FletchingBatch(0, 0, 1, MeowFletching.FLETCHING, PIECES);
            return null;
        }

        boolean stick = (base.getItem() == Items.STICK);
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

        Item product = ArrowParts.of(addTip ? point : existing.tip, existing.feathered || addFeather).item;
        int count = stick && rawTip && rawFeather ? 6 : batch;
        return new FletchingBatch(bases, tips, feathers, product, count);
    }
}
