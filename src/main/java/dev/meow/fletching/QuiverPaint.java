package dev.meow.fletching;

import com.mojang.serialization.Codec;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.item.component.DyedItemColor;

public record QuiverPaint(Map<Part, Integer> colors) {
    public static final QuiverPaint EMPTY = new QuiverPaint(Map.of());
    public static final Codec<QuiverPaint> CODEC = Codec.unboundedMap(Part.CODEC, Codec.intRange(0, 0xffffff))
        .xmap(QuiverPaint::new, QuiverPaint::colors);

    public QuiverPaint { colors = Map.copyOf(colors); }

    public enum Part implements StringRepresentable {
        UPPER("upper", 0, -1), LOWER("lower", 0, 1), STRAP("strap", -1, 0), BANDS("bands", 1, 0);

        public static final Codec<Part> CODEC = StringRepresentable.fromEnum(Part::values);
        private final String name;
        final int dx, dy;

        Part(String name, int dx, int dy) { this.name = name; this.dx = dx; this.dy = dy; }
        @Override public String getSerializedName() { return name; }
    }

    public static boolean wash(ItemStack quiver, Level level, BlockPos pos) {
        var paint = quiver.get(MeowFletching.QUIVER_PAINT);
        if (paint == null || paint.colors().isEmpty()) return false;
        var state = level.getBlockState(pos);
        if (!state.is(Blocks.WATER_CAULDRON)) return false;
        if (!level.isClientSide()) {
            quiver.remove(MeowFletching.QUIVER_PAINT);
            LayeredCauldronBlock.lowerFillLevel(state, level, pos);
            level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.45F, 1.15F);
        }
        return true;
    }

    public QuiverPaint apply(Part part, DyeColor dye) {
        int pigment = net.minecraft.util.CommonColors.TEXTURE_TINT_COLORS.pick(dye) & 0xffffff;
        Integer current = colors.get(part);
        if (current == null) {
            // A first coat leaves a little of the natural lightness of the leather.
            int r = pigment >> 16, g = pigment >> 8 & 255, b = pigment & 255;
            int light = Math.max(r, Math.max(g, b));
            pigment = ((3 * r + light) / 4 << 16) | ((3 * g + light) / 4 << 8) | ((3 * b + light) / 4);
        } else {
            pigment = DyedItemColor.applyDyes(new DyedItemColor(current), List.of(dye)).rgb() & 0xffffff;
        }
        var next = new EnumMap<Part, Integer>(Part.class);
        next.putAll(colors);
        next.put(part, pigment);
        return new QuiverPaint(next);
    }
}
