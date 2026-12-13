package dev.meow.fletching.client.compat;

import dev.meow.fletching.BlueprintShelf;
import dev.meow.fletching.EmbeddedArrows;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/** The lines Jade and WTHIT show: plans and patterns in a fletching table, arrows stuck in a mob. */
public final class BenchTooltip {
    private static final int[] PLANS = {BlueprintShelf.STORAGE, BlueprintShelf.INLAYS, BlueprintShelf.QUIVERS};

    private BenchTooltip() {
    }

    /** Registered for every block; only a fletching table has lines. */
    public static List<Component> table(Level level, BlockPos pos) {
        if (!level.getBlockState(pos).is(Blocks.FLETCHING_TABLE)) return List.of();
        int look = level.getChunkAt(pos).getAttachedOrElse(BlueprintShelf.LOOKS, Map.of()).getOrDefault(pos.asLong(), 0);
        if (look == 0) return List.of();
        var lines = new ArrayList<Component>();
        int patterns = Integer.bitCount(look & ((1 << BlueprintShelf.SIZE) - 1));
        lines.add(Component.translatable("meow_fletching.tooltip.table_patterns", patterns, BlueprintShelf.SIZE)
            .withStyle(ChatFormatting.GRAY));
        for (int plan : PLANS)
            if ((look >> BlueprintShelf.PLAN_SHIFT & plan) != 0)
                lines.add(Component.literal("✦ ").append(new ItemStack(BlueprintShelf.plan(plan)).getHoverName())
                    .withStyle(ChatFormatting.DARK_AQUA));
        return lines;
    }

    public static List<Component> stuckArrows(Entity entity) {
        var marks = entity.getAttached(EmbeddedArrows.MARKS);
        if (marks == null || marks.isEmpty()) return List.of();
        return List.of(Component.translatable("meow_fletching.tooltip.stuck_arrows", marks.size()).withStyle(ChatFormatting.GRAY));
    }
}
