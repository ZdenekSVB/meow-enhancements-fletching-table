package dev.meow.fletching.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.meow.fletching.QuiverAmmo;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ProjectileWeaponItem.class)
abstract class QuiverDrawMixin {
    // Vanilla has already applied Infinity, creative and multishot before it reaches the paid split.
    @WrapOperation(method = "useAmmo", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;split(I)Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack meow$consume(ItemStack ammo, int count, Operation<ItemStack> original,
                                        @Local(argsOnly = true) LivingEntity shooter) {
        var source = ((QuiverAmmo) (Object) ammo).meow$getSupply();
        return source != null && shooter instanceof Player player ? source.take(player, ammo, count) : original.call(ammo, count);
    }
}
