package dev.meow.fletching;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

public enum PocketOrder implements StringRepresentable {
    MANUAL, FIRST, FULLEST;

    public static final EnumCodec<PocketOrder> CODEC = StringRepresentable.fromEnum(PocketOrder::values);
    @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    public PocketOrder next() { return values()[(ordinal() + 1) % values().length]; }
}
