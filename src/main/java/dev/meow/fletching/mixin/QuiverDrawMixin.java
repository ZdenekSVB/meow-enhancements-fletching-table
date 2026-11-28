package dev.meow.fletching.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.meow.fletching.QuiverAmmo;
import dev.meow.fletching.CrossbowPayload;
import dev.meow.fletching.CrossbowUnlock;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.item.Items;
import java.util.List;

@Mixin(ProjectileWeaponItem.class)
abstract class QuiverDrawMixin {
    // A physical object is loaded once, even if the crossbow has Multishot.
    @Inject(method = "draw", at = @At("HEAD"), cancellable = true)
    private static void meow$loadPayload(ItemStack weapon, ItemStack ammo, LivingEntity shooter,
                                         CallbackInfoReturnable<List<ItemStack>> result) {
        if (!weapon.is(Items.CROSSBOW) || !CrossbowPayload.supports(ammo)) return;
        if (shooter instanceof Player player && CrossbowUnlock.missing(player, ammo) != null) {
            result.setReturnValue(List.of());
            return;
        }
        boolean creativeCopy = shooter.hasInfiniteMaterials() && !CrossbowPayload.isTool(ammo);
        var loaded = creativeCopy ? ammo.copyWithCount(1) : ammo.split(1);
        if (creativeCopy)
            loaded.set(net.minecraft.core.component.DataComponents.INTANGIBLE_PROJECTILE, net.minecraft.util.Unit.INSTANCE);
        result.setReturnValue(List.of(loaded));
    }
    // Vanilla has already applied Infinity, creative and multishot before it reaches the paid split.
    @WrapOperation(method = "useAmmo", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;split(I)Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack meow$consume(ItemStack ammo, int count, Operation<ItemStack> original,
                                        @Local(argsOnly = true) LivingEntity shooter) {
        var source = ((QuiverAmmo) (Object) ammo).meow$getSupply();
        return source != null && shooter instanceof Player player ? source.take(player, ammo, count) : original.call(ammo, count);
    }
}
