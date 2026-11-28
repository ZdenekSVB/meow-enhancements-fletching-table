package dev.meow.fletching;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;

final class PiercingArrows {
    private static final ResourceKey<DamageType> SHIELD_PUNCTURE = ResourceKey.create(Registries.DAMAGE_TYPE,
        Identifier.fromNamespaceAndPath(MeowFletching.ID, "shield_puncture"));

    static void afterDamage(LivingEntity target, DamageSource source, float incoming, float remaining, boolean blocked) {
        if (!blocked || remaining != 0 || !source.is(DamageTypes.ARROW)
            || !(source.getDirectEntity() instanceof AbstractArrow arrow)) return;
        var parts = ArrowParts.appearance(arrow.getPickupItemStackOrigin().getItem());
        if (parts == null || parts.tip != MeowFletching.PIERCING_POINT || !arrow.getRandom().nextBoolean()) return;

        // The arrow still ricochets. Resolve the puncture separately so absorption and kill credit work normally.
        var puncture = target.damageSources().source(SHIELD_PUNCTURE, arrow, source.getEntity());
        target.hurtServer((ServerLevel) target.level(), puncture, 1.0f);
    }
}
