package dev.meow.fletching;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record CycleQuiverPayload() implements CustomPacketPayload {
    public static final CycleQuiverPayload INSTANCE = new CycleQuiverPayload();
    public static final Type<CycleQuiverPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(MeowFletching.ID, "cycle_quiver"));
    @Override public Type<CycleQuiverPayload> type() { return TYPE; }
}
