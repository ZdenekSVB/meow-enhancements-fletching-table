package dev.meow.fletching.mixin;

import dev.meow.fletching.ArrowAppearance;
import dev.meow.fletching.ArrowParts;
import dev.meow.fletching.Quiver;
import dev.meow.fletching.CrossbowPayload;
import dev.meow.fletching.CrossbowUnlock;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
abstract class PlayerNockedArrowMixin implements ArrowAppearance {
    @Unique private static final EntityDataAccessor<Byte> MEOW_NOCKED =
        SynchedEntityData.defineId(Player.class, EntityDataSerializers.BYTE);

    @Inject(method = "getProjectile", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ProjectileWeaponItem;getAllSupportedProjectiles()Ljava/util/function/Predicate;"), cancellable = true)
    private void meow$quiverAmmo(ItemStack weapon, CallbackInfoReturnable<ItemStack> cir) {
        if (weapon.getItem() != Items.BOW && weapon.getItem() != Items.CROSSBOW) return;
        ItemStack ammo = Quiver.projectile((Player) (Object) this);
        if (!ammo.isEmpty()) cir.setReturnValue(ammo);
    }

    @Inject(method = "getProjectile", at = @At("HEAD"), cancellable = true)
    private void meow$heldPayload(ItemStack weapon, CallbackInfoReturnable<ItemStack> result) {
        if (!weapon.is(Items.CROSSBOW)) return;
        var player = (Player) (Object) this;
        var main = player.getMainHandItem();
        var off = player.getOffhandItem();
        var other = weapon == main ? off : weapon == off ? main : ItemStack.EMPTY;
        if (CrossbowPayload.supports(other) && CrossbowUnlock.missing(player, other) == null) result.setReturnValue(other);
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void meow$track(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(MEOW_NOCKED, (byte) 0);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void meow$syncNockedArrow(CallbackInfo ci) {
        var player = (Player) (Object) this;
        if (player.level().isClientSide()) return;
        ItemStack active = player.getUseItem();
        byte id = (active.getItem() == Items.BOW) ? ArrowParts.visualId(player.getProjectile(active)) : 0;
        player.getEntityData().set(MEOW_NOCKED, id);
    }

    public ArrowParts meow$visibleArrow() {
        return ArrowParts.fromVisualId(((Player) (Object) this).getEntityData().get(MEOW_NOCKED));
    }
}
