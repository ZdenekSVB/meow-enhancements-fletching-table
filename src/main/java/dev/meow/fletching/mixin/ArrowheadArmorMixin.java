package dev.meow.fletching.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.meow.fletching.ArrowAppearance;
import dev.meow.fletching.MeowFletching;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CombatRules.class)
abstract class ArrowheadArmorMixin {
    @ModifyReturnValue(method = "getDamageAfterAbsorb", at = @At("RETURN"))
    private static float meow$applyHeadShape(float afterArmor, LivingEntity target, float incoming, DamageSource source) {
        if (incoming <= 0 || !(source.getDirectEntity() instanceof ArrowAppearance arrow) || !source.is(DamageTypes.ARROW))
            return afterArmor;
        var parts = arrow.meow$visibleArrow();
        if (parts == null) return afterArmor;

        float absorbed = incoming - afterArmor;
        if (parts.tip == MeowFletching.PIERCING_POINT) {
            // A narrow point deals 55% damage and only feels 35% of vanilla's armor reduction.
            return 0.55f * (incoming - 0.35f * absorbed);
        }
        if (parts.tip == MeowFletching.BARBED_POINT) {
            // Twice normal damage on exposed targets, falling to 0.8x at vanilla's 80% armor cap.
            return afterArmor * (2.0f - 1.5f * (absorbed / incoming));
        }
        return afterArmor;
    }
}
