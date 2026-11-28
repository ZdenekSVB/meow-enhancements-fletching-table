package dev.meow.fletching;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public enum ArrowParts {
    // The ordinal + 1 is the projectile's synced visual ID. Append new variants.
    WOOD(Items.AIR, false, MeowFletching.WOODEN),
    FEATHER(Items.AIR, true, MeowFletching.FEATHERED),
    FLINT(MeowFletching.FLINT_POINT, false, MeowFletching.FLINT),
    COMPLETE(MeowFletching.FLINT_POINT, true, Items.ARROW),
    UNFLETCHED_PIERCING(MeowFletching.PIERCING_POINT, false, MeowFletching.UNFLETCHED_PIERCING),
    PIERCING(MeowFletching.PIERCING_POINT, true, MeowFletching.PIERCING),
    UNFLETCHED_BARBED(MeowFletching.BARBED_POINT, false, MeowFletching.UNFLETCHED_BARBED),
    BARBED(MeowFletching.BARBED_POINT, true, MeowFletching.BARBED);

    public static final float UNFLETCHED_SPEED = 0.75f;
    private static final ArrowParts[] VARIANTS = values();

    public final Item tip;
    public final boolean tipped;
    public final boolean feathered;
    public final Item item;

    ArrowParts(Item tip, boolean feathered, Item item) {
        this.tip = tip;
        this.tipped = tip != Items.AIR;
        this.feathered = feathered;
        this.item = item;
    }

    public static ArrowParts incomplete(ItemStack stack) {
        ArrowParts parts = appearance(stack.getItem());
        return parts != null && !(parts.tipped && parts.feathered) ? parts : null;
    }

    public static ArrowParts of(Item tip, boolean feathered) {
        for (ArrowParts parts : VARIANTS)
            if (parts.tip == tip && parts.feathered == feathered) return parts;
        throw new IllegalArgumentException("Unknown arrow tip: " + tip);
    }

    public static ArrowParts appearance(Item item) {
        for (ArrowParts parts : VARIANTS) if (parts.item == item) return parts;
        return null;
    }

    public static byte visualId(ItemStack stack) {
        ArrowParts parts = appearance(stack.getItem());
        return parts == null ? 0 : (byte) (parts.ordinal() + 1);
    }

    public static ArrowParts fromVisualId(byte id) {
        return id > 0 && id <= VARIANTS.length ? VARIANTS[id - 1] : null;
    }
}
