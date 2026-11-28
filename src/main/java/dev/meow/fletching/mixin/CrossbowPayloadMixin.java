package dev.meow.fletching.mixin;

import dev.meow.fletching.CrossbowPayload;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CrossbowItem.class)
abstract class CrossbowPayloadMixin {
    @Inject(method = "createProjectile", at = @At("HEAD"), cancellable = true)
    private void meow$launchPayload(Level level, LivingEntity shooter, ItemStack weapon, ItemStack ammo,
                                    boolean critical, CallbackInfoReturnable<Projectile> result) {
        if (CrossbowPayload.supports(ammo)) result.setReturnValue(new CrossbowPayload(level, shooter, ammo));
    }
}
