package dev.meow.fletching.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.meow.fletching.BreezeArrows;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerExplosion.class)
abstract class BreezeExplosionMixin {
    @Shadow public abstract Entity getDirectSourceEntity();

    // The same vector feeds server movement and the packet sent to a pushed player.
    @ModifyExpressionValue(method = "hurtEntities", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/phys/Vec3;scale(D)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 meow$pushBesideArrow(Vec3 impulse, @Local Entity target) {
        return getDirectSourceEntity() instanceof BreezeArrows.SideBurst burst ? burst.sidewaysImpulse(target, impulse) : impulse;
    }
}
