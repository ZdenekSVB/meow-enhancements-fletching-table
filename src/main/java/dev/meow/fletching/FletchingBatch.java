package dev.meow.fletching;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public record FletchingBatch(int bases, int tips, int feathers, ItemStack output, int levels, int ingredients) {
    public static final int PIECES = 4;

    private FletchingBatch(int bases, int tips, int feathers, Item product, int count) {
        this(bases, tips, feathers, new ItemStack(product, count), 0, 0);
    }

    public int count() { return output.getCount(); }
    public ItemStack result() { return output.copy(); }

    public static boolean isTip(ItemStack stack) {
        Item item = stack.getItem();
        return HeadMaterial.fromRaw(item) != null || HeadMaterial.isPoint(item);
    }

    public static boolean isFeather(ItemStack stack) {
        return (stack.getItem() == Items.FEATHER) || (stack.getItem() == MeowFletching.FLETCHING) || stack.is(MeowFletching.BOOSTED_FLETCHING);
    }

    public static FletchingBatch match(ItemStack base, ItemStack tip, ItemStack feather, HeadShape shape) {
        if ((!tip.isEmpty() && !isTip(tip)) || (!feather.isEmpty() && !isFeather(feather))) return null;

        var head = HeadMaterial.fromRaw(tip.getItem());
        boolean rawTip = head != null;
        Item point = rawTip ? head.point(shape) : tip.getItem();
        boolean rawFeather = (feather.getItem() == Items.FEATHER);
        if (base.isEmpty()) {
            if (rawTip && feather.isEmpty()) return new FletchingBatch(0, 1, 0, point, PIECES);
            if (rawFeather && tip.isEmpty()) return new FletchingBatch(0, 0, 1, MeowFletching.FLETCHING, PIECES);
            return null;
        }

        boolean boosted = feather.is(MeowFletching.BOOSTED_FLETCHING);
        var assembled = ArrowParts.appearance(base.getItem());
        if (boosted && tip.isEmpty() && assembled != null && assembled.feathered && !base.has(MeowFletching.BOOSTED_FLIGHT)) {
            var upgraded = base.copyWithCount(1);
            upgraded.set(MeowFletching.BOOSTED_FLIGHT, net.minecraft.util.Unit.INSTANCE);
            return new FletchingBatch(1, 0, 1, upgraded, 0, 0);
        }
        ArrowParts.Body material = ArrowParts.Body.fromRaw(base.getItem());
        boolean rawShaft = material != null;
        ArrowParts existing = rawShaft ? ArrowParts.of(material, Items.AIR, false) : ArrowParts.incomplete(base);
        if (existing == null) return null;
        boolean addTip = !tip.isEmpty();
        boolean addFeather = !feather.isEmpty();
        if (!rawShaft && !addTip && !addFeather) return null;
        if ((existing.tipped && addTip) || (existing.feathered && addFeather)) return null;

        // A whole material supplies four pieces. Prepared parts are charged one per arrow.
        int batch = rawShaft || rawTip || rawFeather ? PIECES : 1;
        int bases = rawShaft ? 1 : batch;
        int tips = addTip ? (rawTip ? 1 : batch) : 0;
        int feathers = addFeather ? (rawFeather ? 1 : batch) : 0;
        if (base.getCount() < bases || tip.getCount() < tips || feather.getCount() < feathers) return null;

        Item product = ArrowParts.of(existing.body, addTip ? point : existing.tip, existing.feathered || addFeather).item;
        int count = rawShaft && rawTip && rawFeather ? 6 : batch;
        var output = rawShaft ? new ItemStack(product, count) : base.transmuteCopy(product, count);
        if (boosted) output.set(MeowFletching.BOOSTED_FLIGHT, net.minecraft.util.Unit.INSTANCE);
        return new FletchingBatch(bases, tips, feathers, output, 0, 0);
    }
}
