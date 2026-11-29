package dev.meow.fletching;

import java.util.Locale;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public enum HeadMaterial {
    FLINT(Items.FLINT, 1f, 20), IRON(Items.IRON_INGOT, 1.15f, 60),
    DIAMOND(Items.DIAMOND, 1.30f, 90), NETHERITE(Items.NETHERITE_INGOT, 1.50f, 100);

    public final Item raw;
    public final float damage;
    public final int salvageChance;
    private final Item[] points = new Item[HeadShape.values().length];

    HeadMaterial(Item raw, float damage, int salvageChance) {
        this.raw = raw;
        this.damage = damage;
        this.salvageChance = salvageChance;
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
