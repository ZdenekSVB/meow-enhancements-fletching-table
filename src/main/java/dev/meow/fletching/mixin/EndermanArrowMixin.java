package dev.meow.fletching.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.meow.fletching.ArrowAppearance;
import dev.meow.fletching.ArrowParts;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.monster.Enderman;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Enderman.class)
abstract class EndermanArrowMixin {
    @ModifyExpressionValue(method = "hurtServer", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/damagesource/DamageSource;is(Lnet/minecraft/tags/TagKey;)Z", ordinal = 0))
    private boolean meow$dodgesArrow(boolean projectile, ServerLevel level, DamageSource source, float damage) {
        if (projectile && source.getDirectEntity() instanceof ArrowAppearance arrow) {
            var parts = arrow.meow$visibleArrow();
            if (parts != null && parts.body == ArrowParts.Body.END) return false;
        }
        return projectile;
    }
}
