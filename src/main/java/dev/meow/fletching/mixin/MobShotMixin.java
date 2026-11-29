package dev.meow.fletching.mixin;

import dev.meow.fletching.MobArrows;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Projectile.class)
abstract class MobShotMixin {
    @Inject(method = "applyOnProjectileSpawned", at = @At("TAIL"))
    private void meow$rememberAmmo(ServerLevel level, ItemStack weapon, CallbackInfo ci) {
        if ((Object) this instanceof AbstractArrow arrow && arrow.getOwner() instanceof Mob mob)
            MobArrows.rememberShot(mob, arrow);
    }
}
