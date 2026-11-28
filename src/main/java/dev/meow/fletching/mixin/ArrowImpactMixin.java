package dev.meow.fletching.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.meow.fletching.ArrowParts;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(AbstractArrow.class)
abstract class ArrowImpactMixin {
    // Vanilla scales impact by speed. Normalize our launch penalty before vanilla rounds and rolls a crit.
    @ModifyExpressionValue(method = "onHitEntity", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/phys/Vec3;length()D", ordinal = 0))
    private double meow$referenceSpeed(double speed) {
        var arrow = (AbstractArrow) (Object) this;
        ArrowParts parts = ArrowParts.incomplete(arrow.getPickupItemStackOrigin());
        return parts != null && !parts.feathered ? speed / ArrowParts.UNFLETCHED_SPEED : speed;
    }

    @ModifyArg(method = "onHitEntity", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;hurtOrSimulate(Lnet/minecraft/world/damagesource/DamageSource;F)Z"), index = 1)
    private float meow$tipDamage(float damage) {
        var arrow = (AbstractArrow) (Object) this;
        ArrowParts parts = ArrowParts.incomplete(arrow.getPickupItemStackOrigin());
        return parts != null && !parts.tipped ? damage * 0.5f : damage;
    }
}
