package dev.meow.fletching.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.meow.fletching.ArrowAppearance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ProjectileUtil.class)
abstract class ArrowHitMarginMixin {
    @ModifyReturnValue(method = "computeMargin", at = @At("RETURN"))
    private static float meow$arrowMargin(float margin, Entity projectile) {
        return projectile instanceof ArrowAppearance arrow && arrow.meow$visibleArrow() != null
            ? Math.min(margin, 1f / 16f) : margin;
    }
}
