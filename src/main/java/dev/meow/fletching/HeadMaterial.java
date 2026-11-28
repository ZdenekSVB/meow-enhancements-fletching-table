package dev.meow.fletching;

import java.util.Locale;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public enum HeadMaterial {
    FLINT(Items.FLINT, 1f), IRON(Items.IRON_INGOT, 1.15f),
    DIAMOND(Items.DIAMOND, 1.30f), NETHERITE(Items.NETHERITE_INGOT, 1.50f);

    public final Item raw;
    public final float damage;
    private final Item[] points = new Item[HeadShape.values().length];

    HeadMaterial(Item raw, float damage) {
        this.raw = raw;
        this.damage = damage;
        for (HeadShape shape : HeadShape.values()) {
            String prefix = name().toLowerCase(Locale.ROOT) + "_";
            points[shape.ordinal()] = raw == Items.FLINT ? shape.point()
                : MeowFletching.part(prefix + shape.prefix() + "point");
        }
    }

    public Item point(HeadShape shape) { return points[shape.ordinal()]; }

    public static HeadMaterial fromRaw(Item item) {
        for (var material : values()) if (material.raw == item) return material;
        return null;
    }

    public static boolean isPoint(Item item) {
        for (var material : values())
            for (var point : material.points) if (point == item) return true;
        return false;
    }
}
