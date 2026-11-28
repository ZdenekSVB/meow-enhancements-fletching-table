package dev.meow.fletching;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public enum ShaftUpgrade {
    EMBER_TRAIL(ArrowParts.Body.BLAZE, 2, "upgrade.ember"),
    RIFT_STRIKE(ArrowParts.Body.END, 3, "upgrade.rift"),
    CROSSWIND(ArrowParts.Body.BREEZE, 4, "upgrade.crosswind");

    public static final int LEVELS = 2, LAPIS = 3;
    public final ArrowParts.Body body;
    public final int shelfSlot;

    public final String label;

    ShaftUpgrade(ArrowParts.Body body, int shelfSlot, String label) {
        this.label = label;
        this.body = body;
        this.shelfSlot = shelfSlot;
    }

    public static ShaftUpgrade forMaterial(ItemStack stack) {
        var parts = ArrowParts.appearance(stack.getItem());
        var body = parts == null ? ArrowParts.Body.fromRaw(stack.getItem()) : parts.body;
        if (body == ArrowParts.Body.BLAZE) return EMBER_TRAIL;
        if (body == ArrowParts.Body.END) return RIFT_STRIKE;
        if (body == ArrowParts.Body.BREEZE) return CROSSWIND;
        return null;
    }

    public boolean active(ItemStack stack) {
        return stack.has(MeowFletching.ATTUNED) && forMaterial(stack) == this;
    }

    public FletchingBatch upgrade(ItemStack input) {
        boolean raw = ArrowParts.Body.fromRaw(input.getItem()) != null;
        int count = raw ? FletchingBatch.PIECES : Math.min(FletchingBatch.PIECES, input.getCount());
        var output = raw ? new ItemStack(ArrowParts.of(body, Items.AIR, false).item, count) : input.copyWithCount(count);
        output.set(MeowFletching.ATTUNED, net.minecraft.util.Unit.INSTANCE);
        output.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return new FletchingBatch(raw ? 1 : count, 0, 0, output, LEVELS, LAPIS);
    }
}
