package dev.meow.fletching.client;

import dev.meow.fletching.ArrowInlays;
import dev.meow.fletching.ArrowParts;
import dev.meow.fletching.HeadShape;
import dev.meow.fletching.EmbeddedArrows;
import dev.meow.fletching.FletchingConfig;
import dev.meow.fletching.MeowFletching;
import dev.meow.fletching.ShaftUpgrade;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

final class ArrowTooltip {
    private ArrowTooltip() {}

    static void append(ItemStack stack, List<Component> lines) {
        var parts = ArrowParts.appearance(stack.getItem());
        if (parts == null) return;
        if (FletchingConfig.local().client.arrowDetailsWithShift && !net.minecraft.client.Minecraft.getInstance().hasShiftDown()) {
            lines.add(text("hold_shift").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }

        var inlays = ArrowInlays.of(stack);
        int recovery = inlays.recovery(parts);
        lines.add(text("impact", 100 - recovery, recovery).withStyle(ChatFormatting.YELLOW));
        if (parts.tipped || parts.feathered) {
            var salvaged = Component.empty();
            if (parts.tipped) salvaged.append(text("salvage_head", parts.material.salvageChance));
            if (parts.tipped && parts.feathered) salvaged.append(" · ");
            if (parts.feathered) salvaged.append(text("salvage_feather", EmbeddedArrows.featherChance(stack)));
            lines.add(text("salvage", salvaged).withStyle(ChatFormatting.DARK_AQUA));
        }
        var body = text("body." + parts.body.name().toLowerCase(Locale.ROOT));
        lines.add(text("shaft", body).withStyle(ChatFormatting.GRAY));
        if (parts.tipped) {
            var point = parts.tip.getDefaultInstance().getHoverName();
            int bonus = Math.round((parts.material.damage - 1) * 100);
            lines.add((bonus == 0 ? text("point", point) : text("strong_point", point, bonus)).withStyle(ChatFormatting.GRAY));
            if (parts.shape == HeadShape.BARBED) lines.add(text("barbed").withStyle(ChatFormatting.GRAY));
            if (parts.shape == HeadShape.PIERCING) {
                lines.add(text("piercing").withStyle(ChatFormatting.GRAY));
                lines.add(text("shield").withStyle(ChatFormatting.GRAY));
            }
        } else lines.add(text("no_point").withStyle(ChatFormatting.GRAY));

        var special = dev.meow.fletching.FlightVane.of(stack);
        var settings = FletchingConfig.gameplay();
        int boost = settings.vaneSpeedBonus;
        if (special == dev.meow.fletching.FlightVane.WIND) {
            lines.add(text("wind_feather", boost).withStyle(ChatFormatting.AQUA));
        } else if (special == dev.meow.fletching.FlightVane.TIDE) {
            lines.add(text("water_i").withStyle(ChatFormatting.AQUA));
        } else if (special == dev.meow.fletching.FlightVane.PHANTOM) {
            lines.add(vaneLine(special, text("vane.phantom", settings.phantomDropReduction)));
        } else if (special == dev.meow.fletching.FlightVane.SHULKER) {
            lines.add(vaneLine(special, text("vane.shulker", settings.shulkerRange)));
        } else if (special != null) {
            lines.add(vaneLine(special, text("vane." + special.name().toLowerCase(Locale.ROOT), boost)));
        } else if (!parts.feathered) {
            lines.add(text("no_feather", Math.round((1 - ArrowParts.UNFLETCHED_SPEED) * 100)).withStyle(ChatFormatting.GRAY));
        } else lines.add(text("feather").withStyle(ChatFormatting.GRAY));

        switch (parts.body) {
            case BLAZE -> lines.add(text("blaze").withStyle(ChatFormatting.GOLD));
            case BREEZE -> lines.add(text("breeze").withStyle(ChatFormatting.GOLD));
            case END -> {
                lines.add(text("end").withStyle(ChatFormatting.GOLD));
                lines.add(text("end_drop").withStyle(ChatFormatting.GRAY));
            }
            case COPPER -> {
                lines.add(text("copper").withStyle(ChatFormatting.GOLD));
                lines.add(text("weather").withStyle(ChatFormatting.GRAY));
            }
            default -> {}
        }
        var blueprint = ShaftUpgrade.forMaterial(stack);
        if (blueprint != null && blueprint.active(stack)) {
            var name = Component.translatable("meow_fletching." + blueprint.label);
            lines.add(text("blueprint", name).withStyle(ChatFormatting.LIGHT_PURPLE));
            lines.add(text(blueprint.label).withStyle(ChatFormatting.GRAY));
        }
        if (!ArrowInlays.complete(stack) && inlays.equals(ArrowInlays.EMPTY)) return;
        String slots = inlays.expanded() ? "echo_slots" : "slots";
        lines.add(text(slots, inlays.effects().size(), inlays.capacity()).withStyle(ChatFormatting.GRAY));
        for (var kind : ArrowInlays.Kind.values()) {
            int level = inlays.level(kind);
            if (level == 0) continue;
            String rank = level == 1 ? "I" : "II";
            var line = switch (kind) {
                case RESIN -> text("resin");
                case SLIME -> text("slime", rank, inlays.slimeTicks() / 20);
                case QUARTZ, AMETHYST, PRISMARINE -> text(kind.getSerializedName(), rank, inlays.damageBonus(kind));
            };
            lines.add(line.withStyle(ChatFormatting.AQUA));
        }
    }

    private static MutableComponent text(String key, Object... args) {
        return Component.translatable("meow_fletching.arrow_stats." + key, args);
    }

    private static Component vaneLine(dev.meow.fletching.FlightVane vane, MutableComponent line) {
        return vane.active() ? line.withStyle(ChatFormatting.AQUA) : line.append(text("vane_off")).withStyle(ChatFormatting.DARK_GRAY);
    }
}
