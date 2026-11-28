package dev.meow.fletching.mixin;

import dev.meow.fletching.CrossbowPayload;
import dev.meow.fletching.CrossbowUnlock;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CrossbowItem.class)
abstract class CrossbowPayloadMixin {
    @Inject(method = "use", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/player/Player;getProjectile(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;"))
    private void meow$explainLockedAmmo(Level level, Player player, InteractionHand hand,
                                        CallbackInfoReturnable<InteractionResult> result) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        var other = hand == InteractionHand.MAIN_HAND ? player.getOffhandItem() : player.getMainHandItem();
        var missing = CrossbowUnlock.missing(player, other);
        if (missing != null) missing.showHint(serverPlayer);
    }

    @Inject(method = "performShooting", at = @At("HEAD"), cancellable = true)
    private void meow$checkChargedPayload(Level level, LivingEntity shooter, InteractionHand hand, ItemStack weapon,
                                          float power, float spread, LivingEntity target, CallbackInfo ci) {
        if (!(shooter instanceof ServerPlayer player)) return;
        var charged = weapon.get(DataComponents.CHARGED_PROJECTILES);
        if (charged == null) return;
        for (var round : charged.items()) {
            var missing = CrossbowUnlock.missing(player, round.create());
            if (missing != null) {
                missing.showHint(player);
                ci.cancel();
                return;
            }
        }
    }

    @Inject(method = "createProjectile", at = @At("HEAD"), cancellable = true)
    private void meow$launchPayload(Level level, LivingEntity shooter, ItemStack weapon, ItemStack ammo,
                                    boolean critical, CallbackInfoReturnable<Projectile> result) {
        if (CrossbowPayload.supports(ammo)) result.setReturnValue(new CrossbowPayload(level, shooter, ammo));
    }
}
