package dev.meow.fletching;

import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** The summary Jade and WTHIT read follows the table: plans and patterns in, nothing left once the table is gone. */
public final class TableLookTest {
    @GameTest
    public void summaryFollowsTheTable(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(1, 2, 1));
        level.setBlockAndUpdate(pos, Blocks.FLETCHING_TABLE.defaultBlockState());
        var chunk = level.getChunkAt(pos);
        var shelf = BlueprintShelf.at(level, pos);
        test.assertTrue(look(chunk, pos) == 0, "an empty table shows nothing");

        shelf.install(BlueprintShelf.STORAGE);
        shelf.install(BlueprintShelf.QUIVERS);
        shelf.setItem(1, new ItemStack(BlueprintShelf.pattern(1)));
        shelf.setItem(4, new ItemStack(BlueprintShelf.pattern(4)));
        int expected = (BlueprintShelf.STORAGE | BlueprintShelf.QUIVERS) << BlueprintShelf.PLAN_SHIFT | 1 << 1 | 1 << 4;
        test.assertTrue(look(chunk, pos) == expected, "summary " + look(chunk, pos) + " should be " + expected);
        test.assertTrue(shelf.look() == expected, "the shelf computes the same summary");

        shelf.setItem(4, ItemStack.EMPTY);
        test.assertTrue(look(chunk, pos) == expected - (1 << 4), "a taken pattern leaves the summary");

        level.removeBlock(pos, false);
        test.assertTrue(look(chunk, pos) == 0, "a broken table leaves no summary, got " + look(chunk, pos));
        test.succeed();
    }

    private static int look(net.minecraft.world.level.chunk.LevelChunk chunk, BlockPos pos) {
        return chunk.getAttachedOrElse(BlueprintShelf.LOOKS, Map.of()).getOrDefault(pos.asLong(), 0);
    }
}
