package dev.meow.fletching;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.LightningRodBlock;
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
    BARBED(MeowFletching.BARBED_POINT, true, MeowFletching.BARBED),
    BLAZE_WOOD(Body.BLAZE, WOOD, "blaze_shaft"),
    BLAZE_FEATHER(Body.BLAZE, FEATHER, "blaze_fletched_shaft"),
    BLAZE_FLINT(Body.BLAZE, FLINT, "blaze_unfletched_arrow"),
    BLAZE_COMPLETE(Body.BLAZE, COMPLETE, "blaze_arrow"),
    BLAZE_UNFLETCHED_PIERCING(Body.BLAZE, UNFLETCHED_PIERCING, "blaze_unfletched_piercing_arrow"),
    BLAZE_PIERCING(Body.BLAZE, PIERCING, "blaze_piercing_arrow"),
    BLAZE_UNFLETCHED_BARBED(Body.BLAZE, UNFLETCHED_BARBED, "blaze_unfletched_barbed_arrow"),
    BLAZE_BARBED(Body.BLAZE, BARBED, "blaze_barbed_arrow"),
    END_WOOD(Body.END, WOOD, "end_shaft"),
    END_FEATHER(Body.END, FEATHER, "end_fletched_shaft"),
    END_FLINT(Body.END, FLINT, "end_unfletched_arrow"),
    END_COMPLETE(Body.END, COMPLETE, "end_arrow"),
    END_UNFLETCHED_PIERCING(Body.END, UNFLETCHED_PIERCING, "end_unfletched_piercing_arrow"),
    END_PIERCING(Body.END, PIERCING, "end_piercing_arrow"),
    END_UNFLETCHED_BARBED(Body.END, UNFLETCHED_BARBED, "end_unfletched_barbed_arrow"),
    END_BARBED(Body.END, BARBED, "end_barbed_arrow"),
    BREEZE_WOOD(Body.BREEZE, WOOD, "breeze_shaft"),
    BREEZE_FEATHER(Body.BREEZE, FEATHER, "breeze_fletched_shaft"),
    BREEZE_FLINT(Body.BREEZE, FLINT, "breeze_unfletched_arrow"),
    BREEZE_COMPLETE(Body.BREEZE, COMPLETE, "breeze_arrow"),
    BREEZE_UNFLETCHED_PIERCING(Body.BREEZE, UNFLETCHED_PIERCING, "breeze_unfletched_piercing_arrow"),
    BREEZE_PIERCING(Body.BREEZE, PIERCING, "breeze_piercing_arrow"),
    BREEZE_UNFLETCHED_BARBED(Body.BREEZE, UNFLETCHED_BARBED, "breeze_unfletched_barbed_arrow"),
    BREEZE_BARBED(Body.BREEZE, BARBED, "breeze_barbed_arrow"),
    COPPER_WOOD(Body.COPPER, WOOD, "copper_shaft"),
    COPPER_FEATHER(Body.COPPER, FEATHER, "copper_fletched_shaft"),
    COPPER_FLINT(Body.COPPER, FLINT, "copper_unfletched_arrow"),
    COPPER_COMPLETE(Body.COPPER, COMPLETE, "copper_arrow"),
    COPPER_UNFLETCHED_PIERCING(Body.COPPER, UNFLETCHED_PIERCING, "copper_unfletched_piercing_arrow"),
    COPPER_PIERCING(Body.COPPER, PIERCING, "copper_piercing_arrow"),
    COPPER_UNFLETCHED_BARBED(Body.COPPER, UNFLETCHED_BARBED, "copper_unfletched_barbed_arrow"),
    COPPER_BARBED(Body.COPPER, BARBED, "copper_barbed_arrow");

    public enum Body {
        WOOD, BLAZE, END, BREEZE, COPPER;

        public static Body fromRaw(Item item) {
            if (item == Items.STICK) return WOOD;
            if (item == Items.BLAZE_ROD) return BLAZE;
            if (item == Items.END_ROD) return END;
            if (item == Items.BREEZE_ROD) return BREEZE;
            if (item instanceof BlockItem rod && rod.getBlock() instanceof LightningRodBlock) return COPPER;
            return null;
        }
    }

    public static final float UNFLETCHED_SPEED = 0.75f;
    public static final double END_DROP_SPEED = 0.20;
    private static final ArrowParts[] VARIANTS = values();

    public final Item tip;
    public final boolean tipped;
    public final boolean feathered;
    public final Item item;
    public final Body body;

    ArrowParts(Item tip, boolean feathered, Item item) {
        this(Body.WOOD, tip, feathered, item);
    }

    ArrowParts(Body body, ArrowParts template, String name) {
        this(body, template.tip, template.feathered, MeowFletching.arrow(name));
    }

    ArrowParts(Body body, Item tip, boolean feathered, Item item) {
        this.body = body;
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
        return of(Body.WOOD, tip, feathered);
    }

    public static ArrowParts of(Body body, Item tip, boolean feathered) {
        for (ArrowParts parts : VARIANTS)
            if (parts.body == body && parts.tip == tip && parts.feathered == feathered) return parts;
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
