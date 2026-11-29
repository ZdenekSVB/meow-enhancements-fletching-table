package dev.meow.fletching;

import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

public final class MobArrows {
    private MobArrows() {}

    public static ItemStack choose(RandomSource random, boolean pillager) {
        int roll = random.nextInt(100);
        ArrowParts.Body body;
        HeadShape head = HeadShape.BASIC;
        if (pillager) {
            body = roll < 70 ? ArrowParts.Body.WOOD : roll < 90 ? ArrowParts.Body.BONE : ArrowParts.Body.BAMBOO;
            head = switch (random.nextInt(4)) {
                case 0 -> HeadShape.PIERCING;
                case 1 -> HeadShape.BARBED;
                default -> HeadShape.BASIC;
            };
        } else {
            body = roll < 60 ? ArrowParts.Body.BONE : roll < 85 ? ArrowParts.Body.WOOD
                : roll < 95 ? ArrowParts.Body.BAMBOO : ArrowParts.Body.COPPER;
        }
        var stack = new ItemStack(ArrowParts.of(body, head.point(), true).item);
        if (random.nextInt(5) == 0) stack.set(MeowFletching.INLAYS, new ArrowInlays(false, List.of(ArrowInlays.Kind.AMETHYST)));
        return stack;
    }
}
