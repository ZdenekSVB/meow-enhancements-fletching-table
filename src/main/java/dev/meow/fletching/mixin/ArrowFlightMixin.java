package dev.meow.fletching.mixin;

import dev.meow.fletching.ArrowParts;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ProjectileEntity.class)
abstract class ArrowFlightMixin {
    @Unique
    private boolean meow$unfletched() {
        if (!((Object) this instanceof PersistentProjectileEntity arrow)) return false;
        ArrowParts parts = ArrowParts.incomplete(arrow.getItemStack());
        return parts != null && !parts.feathered;
    }

    @ModifyVariable(method = "calculateVelocity", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float meow$launchSpeed(float speed) {
        return meow$unfletched() ? speed * ArrowParts.UNFLETCHED_SPEED : speed;
    }

    @ModifyVariable(method = "calculateVelocity", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float meow$launchSpread(float spread) {
        return meow$unfletched() ? spread * 2.0f : spread;
    }
}
