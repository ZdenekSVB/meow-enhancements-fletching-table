package dev.meow.fletching;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public enum ArrowParts {
    WOOD(false, false, MeowFletching.WOODEN),
    FEATHER(false, true, MeowFletching.FEATHERED),
    FLINT(true, false, MeowFletching.FLINT),
    COMPLETE(true, true, Items.ARROW);

    public static final float UNFLETCHED_SPEED = 0.75f;

    public final boolean tipped;
    public final boolean feathered;
    public final Item item;

    ArrowParts(boolean tipped, boolean feathered, Item item) {
        this.tipped = tipped;
        this.feathered = feathered;
        this.item = item;
    }

    // Ordinary, tipped and spectral arrows use the original projectile behaviour.
    public static ArrowParts incomplete(ItemStack stack) {
        return incomplete(stack.getItem());
    }

    public static ArrowParts incomplete(Item item) {
        if (item == WOOD.item) return WOOD;
        if (item == FEATHER.item) return FEATHER;
        if (item == FLINT.item) return FLINT;
        return null;
    }

    public static ArrowParts of(boolean tip, boolean feather) {
        if (tip) return feather ? COMPLETE : FLINT;
        return feather ? FEATHER : WOOD;
    }

    public static ArrowParts appearance(Item item) {
        return item == Items.ARROW ? COMPLETE : incomplete(item);
    }

    public static byte visualId(ItemStack stack) {
        ArrowParts parts = appearance(stack.getItem());
        return parts == null ? 0 : (byte) (parts.ordinal() + 1);
    }

    public static ArrowParts fromVisualId(byte id) {
        return switch (id) {
            case 1 -> WOOD;
            case 2 -> FEATHER;
            case 3 -> FLINT;
            case 4 -> COMPLETE;
            default -> null;
        };
    }
}
