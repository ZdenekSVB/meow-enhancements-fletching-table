package dev.meow.fletching;

import net.minecraft.world.item.Item;

public enum HeadShape {
    BASIC, BARBED, PIERCING;

    public String prefix() {
        return this == BASIC ? "" : name().toLowerCase(java.util.Locale.ROOT) + "_";
    }

    public Item point() {
        return switch (this) {
            case BASIC -> MeowFletching.FLINT_POINT;
            case BARBED -> MeowFletching.BARBED_POINT;
            case PIERCING -> MeowFletching.PIERCING_POINT;
        };
    }

    public boolean available(BlueprintShelf shelf) {
        return this == BASIC || shelf.installed(this == BARBED ? 0 : 1);
    }
}
