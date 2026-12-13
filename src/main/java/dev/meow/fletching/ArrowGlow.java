package dev.meow.fletching;

import java.util.List;
import net.minecraft.world.item.Item;

/** How brightly fiery arrows glow with LambDynamicLights, in hand and in flight. */
public final class ArrowGlow {
    /** A blaze rod shaft, like a blaze rod in hand. */
    public static final int BLAZE_SHAFT = 8;
    /** A blaze shaft tuned with Ember Trail. */
    public static final int EMBER_TRAIL = 12;
    /** A blaze vane, on any shaft. */
    public static final int BLAZE_VANE = 10;

    private ArrowGlow() {}

    public static int shaft(boolean emberTrail) { return emberTrail ? EMBER_TRAIL : BLAZE_SHAFT; }

    /** Every arrow, shaft and half-built arrow with a blaze rod shaft. */
    public static List<Item> blazeShafts() {
        return java.util.Arrays.stream(ArrowParts.values()).filter(parts -> parts.body == ArrowParts.Body.BLAZE).map(parts -> parts.item).toList();
    }
}
