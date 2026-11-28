package dev.meow.fletching;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;

public record CycleQuiverSlotPayload(int slot, boolean forward) implements CustomPacketPayload {
    public static final Type<CycleQuiverSlotPayload> TYPE =
        new Type<>(Identifier.fromNamespaceAndPath(MeowFletching.ID, "cycle_quiver_slot"));
    public static final StreamCodec<ByteBuf, CycleQuiverSlotPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, CycleQuiverSlotPayload::slot, ByteBufCodecs.BOOL, CycleQuiverSlotPayload::forward,
        CycleQuiverSlotPayload::new);

    @Override public Type<CycleQuiverSlotPayload> type() { return TYPE; }

    public static CycleQuiverSlotPayload preferred(boolean forward) {
        return new CycleQuiverSlotPayload(Inventory.NOT_FOUND_INDEX, forward);
    }

    void apply(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        boolean preferred = slot == Inventory.NOT_FOUND_INDEX;
        if (!preferred && slot != Inventory.SLOT_OFFHAND && (slot < 0 || slot >= Inventory.INVENTORY_SIZE)) return;
        var quiver = preferred ? Quiver.find(player) : inventory.getItem(slot);
        if (!Quiver.cycle(quiver, forward)) return;
        inventory.setChanged();
        // The offhand is absent from most open menus, including the portable quiver.
        if (quiver == player.getOffhandItem() && player.containerMenu != player.inventoryMenu)
            player.connection.send(inventory.createInventoryUpdatePacket(Inventory.SLOT_OFFHAND));
    }
}
