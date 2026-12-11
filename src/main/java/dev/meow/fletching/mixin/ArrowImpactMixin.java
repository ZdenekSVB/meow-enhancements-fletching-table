package dev.meow.fletching.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.meow.fletching.ArrowParts;
import dev.meow.fletching.ArrowInlays;
import dev.meow.fletching.EmbeddedArrows;
import dev.meow.fletching.MeowFletching;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.damagesource.DamageSource;
import dev.meow.fletching.ArrowAppearance;
import dev.meow.fletching.BlazeEmbers;
import dev.meow.fletching.BreezeArrows;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import dev.meow.fletching.ShaftUpgrade;
import net.minecraft.world.phys.EntityHitResult;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractArrow.class)
abstract class ArrowImpactMixin {
    @Shadow protected abstract boolean isInGround();
    @Unique private double meow$traveled;
    @Unique private IntOpenHashSet meow$pushed;

    @Inject(method = "tick", at = @At("HEAD"))
    private void meow$resetCrosswindTargets(CallbackInfo ci) {
        // Piercing can split one tick into multiple movement segments.
        if (meow$pushed != null) meow$pushed.clear();
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void meow$dropSlowEndArrow(CallbackInfo ci) {
        var arrow = (AbstractArrow) (Object) this;
        if (!(arrow.level() instanceof ServerLevel level) || !(arrow instanceof ArrowAppearance appearance)
            || arrow.isRemoved() || isInGround()) return;
        var parts = appearance.meow$visibleArrow();
        if (parts == null || parts.body != ArrowParts.Body.END
            || arrow.getDeltaMovement().lengthSqr() >= ArrowParts.END_DROP_SPEED * ArrowParts.END_DROP_SPEED) return;
        if (arrow.pickup == AbstractArrow.Pickup.ALLOWED)
            arrow.spawnAtLocation(level, arrow.getPickupItemStackOrigin().copyWithCount(1));
        arrow.discard();
    }

    @Unique private boolean meow$isBlaze() {
        if (!((Object) this instanceof ArrowAppearance arrow)) return false;
        var parts = arrow.meow$visibleArrow();
        return parts != null && parts.body == ArrowParts.Body.BLAZE;
    }

    @ModifyExpressionValue(method = "onHitEntity", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/projectile/arrow/AbstractArrow;isOnFire()Z"))
    private boolean meow$igniteTarget(boolean burning) {
        return burning || (meow$isBlaze() && !((AbstractArrow) (Object) this).isInWater());
    }

    @WrapOperation(method = "stepMoveAndHit", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/projectile/arrow/AbstractArrow;applyEffectsFromBlocks(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;)V"))
    private void meow$flightEffects(AbstractArrow arrow, Vec3 from, Vec3 to, Operation<Void> original) {
        original.call(arrow, from, to);
        if (!(arrow.level() instanceof ServerLevel level)) return;
        var stack = arrow.getPickupItemStackOrigin();
        if (ShaftUpgrade.EMBER_TRAIL.active(stack)) {
            meow$traveled = BlazeEmbers.trail(level, arrow, from, to, meow$traveled);
        } else if (ShaftUpgrade.CROSSWIND.active(stack)) {
            if (meow$pushed == null) meow$pushed = new IntOpenHashSet();
            BreezeArrows.crosswind(level, arrow, from, to, meow$pushed);
        }
    }

    @Unique private static boolean meow$survives(AbstractArrow arrow, ServerLevel level, Vec3 point) {
        var stack = arrow.getPickupItemStackOrigin();
        var parts = ArrowParts.appearance(stack.getItem());
        return parts == null || parts.survivesImpact(arrow, level, point);
    }

    @WrapOperation(method = "onHitEntity", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/projectile/arrow/AbstractArrow;spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/item/ItemEntity;"))
    private ItemEntity meow$recoverRicochet(AbstractArrow arrow, ServerLevel level, ItemStack stack, float offset,
                                            Operation<ItemEntity> original) {
        return meow$survives(arrow, level, arrow.position()) ? original.call(arrow, level, stack, offset) : null;
    }

    @WrapOperation(method = "onHitEntity", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/LivingEntity;setArrowCount(I)V"))
    private void meow$countEmbedded(LivingEntity target, int count, Operation<Void> original) {
        var arrow = (AbstractArrow) (Object) this;
        // Our own renderer tracks the exact surviving projectiles on mobs.
        if (!(target instanceof Mob) || ArrowParts.appearance(arrow.getPickupItemStackOrigin().getItem()) == null)
            original.call(target, count);
    }

    // A piercing projectile that has exhausted its enchantment never hits this next target.
    @Inject(method = "onHitEntity", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/projectile/arrow/AbstractArrow;discard()V", ordinal = 0))
    private void meow$exhaustedPiercing(EntityHitResult hit, CallbackInfo ci) {
        if (!(hit.getEntity() instanceof Mob)) meow$dropOnNonMob(hit);
    }

    @Inject(method = "onHitEntity", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/projectile/arrow/AbstractArrow;discard()V", ordinal = 1))
    private void meow$returnSurvivingArrow(EntityHitResult hit, CallbackInfo ci) {
        if (hit.getEntity() instanceof Mob mob) {
            var arrow = (AbstractArrow) (Object) this;
            var parts = ArrowParts.appearance(arrow.getPickupItemStackOrigin().getItem());
            if (parts != null && arrow.level() instanceof ServerLevel level)
                EmbeddedArrows.hit(level, mob, arrow, hit.getLocation(), parts);
        } else meow$dropOnNonMob(hit);
    }

    @Unique private void meow$dropOnNonMob(EntityHitResult hit) {
        var arrow = (AbstractArrow) (Object) this;
        var stack = arrow.getPickupItemStackOrigin();
        if (arrow.pickup == AbstractArrow.Pickup.ALLOWED && ArrowParts.appearance(stack.getItem()) != null
            && arrow.level() instanceof ServerLevel level && meow$survives(arrow, level, hit.getLocation())) {
            var drop = arrow.spawnAtLocation(level, stack.copyWithCount(1));
            if (drop != null) drop.setPos(hit.getLocation());
        }
    }

    @Inject(method = "onHitBlock", at = @At("TAIL"))
    private void meow$igniteBlock(BlockHitResult hit, CallbackInfo ci) {
        var arrow = (AbstractArrow) (Object) this;
        if (meow$isBlaze() && arrow.level() instanceof ServerLevel level && !arrow.isInWater())
            BlazeEmbers.ignite(level, arrow, hit);
        if (arrow.level() instanceof ServerLevel level) {
            var outsideFace = hit.getLocation().add(hit.getDirection().getUnitVec3().scale(0.06));
            if (!meow$survives(arrow, level, outsideFace)) arrow.discard();
        }
    }
    // Vanilla scales impact by speed. Normalize our launch penalty before vanilla rounds and rolls a crit.
    @ModifyExpressionValue(method = "onHitEntity", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/phys/Vec3;length()D", ordinal = 0))
    private double meow$referenceSpeed(double speed) {
        var arrow = (AbstractArrow) (Object) this;
        if (arrow instanceof dev.meow.fletching.ArrowAppearance appearance && appearance.meow$vaneBoost() != 1)
            return speed / appearance.meow$vaneBoost();
        ArrowParts parts = ArrowParts.incomplete(arrow.getPickupItemStackOrigin());
        return parts != null && !parts.feathered ? speed / ArrowParts.UNFLETCHED_SPEED : speed;
    }

    @WrapOperation(method = "onHitEntity", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;hurtOrSimulate(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean meow$tipDamage(Entity target, DamageSource source, float damage, Operation<Boolean> original) {
        var arrow = (AbstractArrow) (Object) this;
        var stack = arrow.getPickupItemStackOrigin();
        var parts = ArrowParts.appearance(stack.getItem());
        if (parts == null) return original.call(target, source, damage);
        var upgrades = ArrowInlays.of(stack);
        float adjusted = damage * (parts.tipped ? parts.material.damage : 0.5f) * upgrades.damageMultiplier(target.getType());
        boolean hit = original.call(target, source, adjusted);
        int slimeTicks = upgrades.slimeTicks();
        if (hit && slimeTicks > 0 && target instanceof LivingEntity living && target.level() instanceof ServerLevel) {
            living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, slimeTicks), arrow.getOwner());
            living.addEffect(new MobEffectInstance(MobEffects.OOZING, slimeTicks), arrow.getOwner());
        }
        return hit;
    }
}
