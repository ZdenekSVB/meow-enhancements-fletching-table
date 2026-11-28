package dev.meow.fletching;

import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringRepresentable;

public enum QuiverPriority implements StringRepresentable {
    HOTBAR, BACKPACK, FULLEST;

    public static final EnumCodec<QuiverPriority> CODEC = StringRepresentable.fromEnum(QuiverPriority::values);
    private static final StreamCodec<ByteBuf, QuiverPriority> NETWORK = ByteBufCodecs.fromCodec(CODEC);
    public static final AttachmentType<QuiverPriority> PREFERENCE = AttachmentRegistry.create(
        Identifier.fromNamespaceAndPath(MeowFletching.ID, "quiver_priority"),
        builder -> builder.copyOnDeath().syncWith(NETWORK, AttachmentSyncPredicate.targetOnly()));

    @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }

    public record Update(QuiverPriority priority) implements CustomPacketPayload {
        public static final Type<Update> TYPE = new Type<>(Identifier.fromNamespaceAndPath(MeowFletching.ID, "set_quiver_priority"));
        public static final StreamCodec<ByteBuf, Update> CODEC = NETWORK.map(Update::new, Update::priority);
        @Override public Type<Update> type() { return TYPE; }
    }
}
