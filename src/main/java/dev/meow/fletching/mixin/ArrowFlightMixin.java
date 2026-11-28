package dev.meow.fletching.mixin;

import dev.meow.fletching.ArrowParts;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Projectile.class)
abstract class ArrowFlightMixin {
    @Unique
    private boolean meow$unfletched() {
        if (!((Object) this instanceof AbstractArrow arrow)) return false;
        ArrowParts parts = ArrowParts.incomplete(arrow.getPickupItemStackOrigin());
        return parts != null && !parts.feathered;
    }

    @ModifyVariable(method = "getMovementToShoot", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float meow$launchSpeed(float speed) {
        return meow$unfletched() ? speed * ArrowParts.UNFLETCHED_SPEED : speed;
    }

    @ModifyVariable(method = "getMovementToShoot", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float meow$launchSpread(float spread) {
        return meow$unfletched() ? spread * 2.0f : spread;
    }
}
