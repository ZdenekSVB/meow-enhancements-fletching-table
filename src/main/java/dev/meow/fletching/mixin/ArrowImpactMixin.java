package dev.meow.fletching.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.meow.fletching.ArrowParts;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(PersistentProjectileEntity.class)
abstract class ArrowImpactMixin {
    // Vanilla scales impact by speed. Normalize our launch penalty before vanilla rounds and rolls a crit.
    @ModifyExpressionValue(method = "onEntityHit", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/util/math/Vec3d;length()D", ordinal = 0))
    private double meow$referenceSpeed(double speed) {
        var arrow = (PersistentProjectileEntity) (Object) this;
        ArrowParts parts = ArrowParts.incomplete(arrow.getItemStack());
        return parts != null && !parts.feathered ? speed / ArrowParts.UNFLETCHED_SPEED : speed;
    }

    @ModifyArg(method = "onEntityHit", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/entity/Entity;damage(Lnet/minecraft/entity/damage/DamageSource;F)Z"), index = 1)
    private float meow$tipDamage(float damage) {
        var arrow = (PersistentProjectileEntity) (Object) this;
        ArrowParts parts = ArrowParts.incomplete(arrow.getItemStack());
        return parts != null && !parts.tipped ? damage * 0.5f : damage;
    }
}
