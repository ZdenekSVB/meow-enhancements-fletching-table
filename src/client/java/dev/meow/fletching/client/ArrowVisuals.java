package dev.meow.fletching.client;

import dev.meow.fletching.ArrowAppearance;
import dev.meow.fletching.ArrowParts;
import dev.meow.fletching.MeowFletching;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import java.util.EnumMap;

public final class ArrowVisuals {
    enum Pose { BOW_0, BOW_1, BOW_2, CROSSBOW }
    static final ArrowParts[] VARIANTS = {ArrowParts.WOOD, ArrowParts.FEATHER, ArrowParts.FLINT};
    private static final EnumMap<ArrowParts, Identifier[]> MODELS = new EnumMap<>(ArrowParts.class);
    private static final EnumMap<ArrowParts, Identifier> PROJECTILES = new EnumMap<>(ArrowParts.class);

    static {
        for (var parts : VARIANTS) {
            String name = BuiltInRegistries.ITEM.getKey(parts.item).getPath();
            PROJECTILES.put(parts, Identifier.fromNamespaceAndPath(MeowFletching.ID, "textures/entity/projectiles/" + name + ".png"));
            var models = new Identifier[Pose.values().length];
            for (Pose pose : Pose.values()) {
                String suffix = pose.name().toLowerCase(java.util.Locale.ROOT);
                models[pose.ordinal()] = Identifier.fromNamespaceAndPath(MeowFletching.ID, "item/nocked/" + name + "_" + suffix);
            }
            MODELS.put(parts, models);
        }
    }

    static Identifier model(ArrowParts parts, Pose pose) {
        return MODELS.get(parts)[pose.ordinal()];
    }

    public static Identifier projectile(ArrowParts parts) { return PROJECTILES.get(parts); }

    public static Identifier nockedModel(ItemStack stack, LivingEntity holder) {
        ArrowParts parts;
        Pose pose;
        if ((stack.getItem() == Items.BOW) && holder != null && holder.getUseItem() == stack) {
            parts = holder instanceof RemotePlayer
                ? ((ArrowAppearance) holder).meow$visibleArrow()
                : ArrowParts.incomplete(holder.getProjectile(stack));
            int ticks = holder.getTicksUsingItem();
            pose = ticks >= 18 ? Pose.BOW_2 : ticks >= 13 ? Pose.BOW_1 : Pose.BOW_0;
        } else if ((stack.getItem() == Items.CROSSBOW)) {
            var chamber = stack.get(DataComponents.CHARGED_PROJECTILES);
            if (chamber == null || chamber.isEmpty()) return null;
            if (chamber.contains(Items.FIREWORK_ROCKET)) return null;
            parts = ArrowParts.incomplete(chamber.items().getFirst().item().value());
            pose = Pose.CROSSBOW;
        } else return null;
        return parts == null ? null : model(parts, pose);
    }
}
