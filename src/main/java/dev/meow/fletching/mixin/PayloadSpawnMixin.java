package dev.meow.fletching.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.meow.fletching.CrossbowPayload;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Our crossbow payloads fly as {@link CrossbowPayload}. OmniCrossbow wraps the same spawn and swaps in its own
 * projectile for any item it has a behavior for (torches, buckets...), even on a crossbow without its Omni
 * enchantment. The higher priority makes this wrapper the outer one: without Omni the payload spawns as ours,
 * with Omni the player chose OmniCrossbow, so its wrapper decides.
 */
@Mixin(value = ProjectileWeaponItem.class, priority = 1100)
abstract class PayloadSpawnMixin {
    @WrapOperation(method = "shoot", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/projectile/Projectile;spawnProjectile(Lnet/minecraft/world/entity/projectile/Projectile;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Ljava/util/function/Consumer;)Lnet/minecraft/world/entity/projectile/Projectile;"))
    private Projectile meow$keepPayload(Projectile projectile, ServerLevel level, ItemStack ammo, Consumer<Projectile> init,
                                        Operation<Projectile> original, @Local(argsOnly = true) ItemStack weapon) {
        if (projectile instanceof CrossbowPayload && !CrossbowPayload.omniEnchanted(weapon))
            return Projectile.spawnProjectile(projectile, level, ammo, init);
        return original.call(projectile, level, ammo, init);
    }
}
