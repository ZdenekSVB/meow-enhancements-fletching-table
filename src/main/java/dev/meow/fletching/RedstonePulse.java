package dev.meow.fletching;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.SignalGetter;
import net.minecraft.world.level.block.Blocks;

public final class RedstonePulse {
    private static final int DURATION = 20;
    private static final Codec<Map<BlockPos, Long>> CODEC = Codec.mapPair(
        BlockPos.CODEC.fieldOf("pos"), Codec.LONG.fieldOf("until")).codec().listOf().xmap(
        entries -> entries.stream().collect(Collectors.toMap(Pair::getFirst, Pair::getSecond)),
        map -> map.entrySet().stream().map(entry -> Pair.of(entry.getKey(), entry.getValue())).toList());
    private static final AttachmentType<Map<BlockPos, Long>> PULSES = AttachmentRegistry.create(
        Identifier.fromNamespaceAndPath(MeowFletching.ID, "redstone_pulses"), builder -> builder.persistent(CODEC));

    static void initialize() {
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            var pulses = level.getAttached(PULSES);
            if (pulses == null) return;
            long now = level.getGameTime();
            var expired = pulses.entrySet().stream()
                .filter(entry -> entry.getValue() <= now && level.isLoaded(entry.getKey()))
                .map(Map.Entry::getKey).toList();
            if (expired.isEmpty()) return;
            var remaining = new HashMap<>(pulses);
            expired.forEach(remaining::remove);
            if (remaining.isEmpty()) level.removeAttached(PULSES);
            else level.setAttached(PULSES, remaining);
            expired.forEach(pos -> notifyCircuit(level, pos));
        });
    }

    static void trigger(ServerLevel level, BlockPos pos) {
        var pulses = new HashMap<>(level.getAttachedOrElse(PULSES, Map.of()));
        var previous = pulses.put(pos.immutable(), level.getGameTime() + DURATION);
        level.setAttached(PULSES, pulses);
        if (previous == null || previous <= level.getGameTime()) notifyCircuit(level, pos);
    }

    public static boolean isPowered(SignalGetter world, BlockPos pos) {
        if (!(world instanceof ServerLevel level)) return false;
        var pulses = level.getAttached(PULSES);
        return pulses != null && pulses.getOrDefault(pos, 0L) > level.getGameTime();
    }

    private static void notifyCircuit(ServerLevel level, BlockPos pos) {
        level.neighborChanged(pos, Blocks.REDSTONE_BLOCK, null);
        level.updateNeighborsAt(pos, Blocks.REDSTONE_BLOCK);
    }
}
