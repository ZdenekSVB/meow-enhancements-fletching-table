package dev.meow.fletching.client;

import dev.meow.fletching.ArrowAppearance;
import dev.meow.fletching.ArrowParts;
import dev.meow.fletching.MeowFletching;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import java.util.EnumMap;

public final class ArrowVisuals {
    enum Pose { BOW_0, BOW_1, BOW_2, CROSSBOW }
    static final ArrowParts[] VARIANTS = {ArrowParts.WOOD, ArrowParts.FEATHER, ArrowParts.FLINT};
    private static final EnumMap<ArrowParts, Identifier[]> MODELS = new EnumMap<>(ArrowParts.class);
    private static final EnumMap<ArrowParts, Identifier> PROJECTILES = new EnumMap<>(ArrowParts.class);

    static {
        for (var parts : VARIANTS) {
            String name = Registries.ITEM.getId(parts.item).getPath();
            PROJECTILES.put(parts, Identifier.of(MeowFletching.ID, "textures/entity/projectiles/" + name + ".png"));
            var models = new Identifier[Pose.values().length];
            for (Pose pose : Pose.values()) {
                String suffix = pose.name().toLowerCase(java.util.Locale.ROOT);
                models[pose.ordinal()] = Identifier.of(MeowFletching.ID, "item/nocked/" + name + "_" + suffix);
            }
            MODELS.put(parts, models);
        }
    }

    static void register() {
        ModelLoadingPlugin.register(context -> MODELS.values().forEach(context::addModels));
    }

    static Identifier model(ArrowParts parts, Pose pose) {
        return MODELS.get(parts)[pose.ordinal()];
    }

    public static Identifier projectile(ArrowParts parts) { return PROJECTILES.get(parts); }

    public static Identifier nockedModel(ItemStack stack, LivingEntity holder) {
        ArrowParts parts;
        Pose pose;
        if (stack.isOf(Items.BOW) && holder != null && holder.getActiveItem() == stack) {
            parts = holder instanceof OtherClientPlayerEntity
                ? ((ArrowAppearance) holder).meow$visibleArrow()
                : ArrowParts.incomplete(holder.getProjectileType(stack));
            int ticks = holder.getItemUseTime();
            pose = ticks >= 18 ? Pose.BOW_2 : ticks >= 13 ? Pose.BOW_1 : Pose.BOW_0;
        } else if (stack.isOf(Items.CROSSBOW)) {
            var chamber = stack.get(DataComponentTypes.CHARGED_PROJECTILES);
            if (chamber == null || chamber.isEmpty()) return null;
            if (chamber.contains(Items.FIREWORK_ROCKET)) return null;
            parts = ArrowParts.incomplete(chamber.getProjectiles().getFirst());
            pose = Pose.CROSSBOW;
        } else return null;
        return parts == null ? null : model(parts, pose);
    }
}
