package dev.meow.fletching;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;

public record ArrowInlays(boolean expanded, List<Kind> effects) {
    public enum Kind implements StringRepresentable {
        RESIN(Items.RESIN_CLUMP, 1), SLIME(Items.SLIME_BALL, 1), PRISMARINE(Items.PRISMARINE_SHARD, 2),
        QUARTZ(Items.QUARTZ, 2), AMETHYST(Items.AMETHYST_SHARD, 2);

        final Item ingredient;
        final int maxLevel;
        Kind(Item ingredient, int maxLevel) { this.ingredient = ingredient; this.maxLevel = maxLevel; }
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final ArrowInlays EMPTY = new ArrowInlays(false, List.of());
    public static final int RESIN_BONUS = 20, SLOW_TICKS = 100, OOZING_TICKS = 200;
    public static final float BOOST_SPEED = 1.25f;
    public static final TagKey<EntityType<?>> NETHER_MOBS = TagKey.create(Registries.ENTITY_TYPE,
        Identifier.fromNamespaceAndPath(MeowFletching.ID, "nether_mobs"));
    public static final Codec<ArrowInlays> CODEC = RecordCodecBuilder.<ArrowInlays>create(i -> i.group(
        Codec.BOOL.optionalFieldOf("expanded", false).forGetter(ArrowInlays::expanded),
        StringRepresentable.fromEnum(Kind::values).listOf(0, 2).fieldOf("effects").forGetter(ArrowInlays::effects)
    ).apply(i, ArrowInlays::new)).validate(value -> {
        if (value.effects.size() > value.capacity() || value.effects.stream().anyMatch(k -> value.level(k) > k.maxLevel))
            return DataResult.error(() -> "Invalid arrow upgrade levels");
        return DataResult.success(value);
    });

    public ArrowInlays { effects = List.copyOf(effects); }
    public static ArrowInlays of(ItemStack stack) { return stack.getOrDefault(MeowFletching.INLAYS, EMPTY); }
    public int capacity() { return expanded ? 2 : 1; }
    public int level(Kind kind) { return java.util.Collections.frequency(effects, kind); }
    public static boolean complete(ItemStack stack) {
        var parts = ArrowParts.appearance(stack.getItem());
        return parts != null && parts.tipped && parts.feathered;
    }
    public static boolean ingredient(ItemStack stack) {
        if (stack.is(Items.ECHO_SHARD)) return true;
        for (var kind : Kind.values()) if (stack.is(kind.ingredient)) return true;
        return false;
    }
    public static FletchingBatch apply(ItemStack arrow, ItemStack material) {
        if (!complete(arrow) || material.isEmpty()) return null;
        var old = of(arrow);
        ArrowInlays next;
        if (material.is(Items.ECHO_SHARD) && !old.expanded) {
            next = new ArrowInlays(true, old.effects);
        } else {
            if (old.effects.size() >= old.capacity()) return null;
            Kind kind = null;
            for (var candidate : Kind.values()) if (material.is(candidate.ingredient)) kind = candidate;
            if (kind == null || old.level(kind) >= kind.maxLevel) return null;
            var slots = new ArrayList<>(old.effects);
            slots.add(kind);
            next = new ArrowInlays(old.expanded, slots);
        }
        int count = Math.min(FletchingBatch.PIECES, arrow.getCount());
        var output = arrow.copyWithCount(count);
        output.set(MeowFletching.INLAYS, next);
        return new FletchingBatch(count, 1, 0, output, 0, 0);
    }
    public int recovery(ArrowParts parts) { return Math.min(100, parts.body.recovery + RESIN_BONUS * level(Kind.RESIN)); }

    public float damageMultiplier(EntityType<?> target) {
        int bonus = damageBonus(Kind.AMETHYST);
        if (target.builtInRegistryHolder().is(EntityTypeTags.AQUATIC)) bonus += damageBonus(Kind.PRISMARINE);
        if (target.builtInRegistryHolder().is(NETHER_MOBS)) bonus += damageBonus(Kind.QUARTZ);
        return 1 + bonus / 100f;
    }
    public int damageBonus(Kind kind) {
        int level = level(kind);
        return switch (kind) {
            case AMETHYST -> level == 2 ? 15 : level * 10;
            case PRISMARINE, QUARTZ -> level == 2 ? 25 : level * 10;
            default -> 0;
        };
    }
}
