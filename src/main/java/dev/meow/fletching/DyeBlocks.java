package dev.meow.fletching;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.ColorCollection;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

final class DyeBlocks {
    private static final Map<Block, ColorCollection<Block>> FAMILIES = new IdentityHashMap<>();
    static {
        for (var family : List.of(Blocks.WOOL, Blocks.WOOL_STAIRS, Blocks.WOOL_SLAB, Blocks.CARPET,
            Blocks.CONCRETE_POWDER, Blocks.CONCRETE, Blocks.CONCRETE_STAIRS, Blocks.CONCRETE_SLAB,
            Blocks.DYED_TERRACOTTA, Blocks.STAINED_GLASS, Blocks.STAINED_GLASS_PANE, Blocks.DYED_CANDLE,
            Blocks.BED, Blocks.DYED_SHULKER_BOX, Blocks.BANNER, Blocks.WALL_BANNER)) {
            for (var color : DyeColor.values()) FAMILIES.put(family.pick(color), family);
        }
        FAMILIES.put(Blocks.GLASS, Blocks.STAINED_GLASS);
        FAMILIES.put(Blocks.GLASS_PANE, Blocks.STAINED_GLASS_PANE);
        FAMILIES.put(Blocks.TERRACOTTA, Blocks.DYED_TERRACOTTA);
        FAMILIES.put(Blocks.CANDLE, Blocks.DYED_CANDLE);
        FAMILIES.put(Blocks.SHULKER_BOX, Blocks.DYED_SHULKER_BOX);
    }

    static boolean recolor(ServerLevel level, ServerPlayer player, BlockPos pos, DyeColor color) {
        var state = level.getBlockState(pos);
        var family = FAMILIES.get(state.getBlock());
        if (family == null) return false;
        var result = family.pick(color);
        if (state.is(result)) return false;
        if (state.getBlock() instanceof AbstractBedBlock) {
            var other = pos.relative(AbstractBedBlock.getConnectedDirection(state));
            var second = level.getBlockState(other);
            if (!second.is(state.getBlock()) || second.getValue(AbstractBedBlock.FACING) != state.getValue(AbstractBedBlock.FACING)
                || second.getValue(AbstractBedBlock.PART) == state.getValue(AbstractBedBlock.PART)
                || state.getValue(AbstractBedBlock.OCCUPIED) || second.getValue(AbstractBedBlock.OCCUPIED)
                || !CrossbowPayload.mayAct(level, player, other)) return false;
            changeColor(level, other, second, result);
        }
        changeColor(level, pos, state, result);
        return true;
    }

    private static void changeColor(ServerLevel level, BlockPos pos, BlockState before, Block result) {
        var blockEntity = level.getBlockEntity(pos);
        var data = blockEntity == null ? null : blockEntity.saveWithoutMetadata(level.registryAccess());
        // Swapping the colour must neither break the second half of a bed nor spill a shulker box.
        var after = result.withPropertiesOf(before);
        level.setBlock(pos, after, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS);
        var recolored = level.getBlockEntity(pos);
        if (data != null && recolored != null) {
            recolored.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data));
            recolored.setChanged();
        }
    }
}
