package dev.meow.fletching.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.meow.fletching.ArrowParts;
import dev.meow.fletching.ArrowAppearance;
import dev.meow.fletching.BreezeArrows;
import dev.meow.fletching.CopperArrows;
import dev.meow.fletching.ShaftUpgrade;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Projectile.class)
abstract class ArrowFlightMixin {
    @Shadow protected abstract boolean canHitEntity(Entity entity);
    @Shadow protected abstract ProjectileDeflection hitTargetOrDeflectSelf(HitResult hit);

    @WrapMethod(method = "onHit")
    private void meow$shaftImpact(HitResult hit, Operation<Void> original) {
        // A block hit zeroes the arrow velocity before its impact effect runs.
        var incoming = ((Projectile) (Object) this).getDeltaMovement();
        original.call(hit);
        if (!((Object) this instanceof AbstractArrow arrow) || !(arrow instanceof ArrowAppearance appearance)
            || !(arrow.level() instanceof ServerLevel level) || hit.getType() == HitResult.Type.MISS) return;
        var parts = appearance.meow$visibleArrow();
        if (parts == null) return;
        if (parts.body == ArrowParts.Body.BREEZE) BreezeArrows.burst(level, arrow, hit, incoming);
        if (parts.body == ArrowParts.Body.COPPER) CopperArrows.onImpact(level, arrow, hit);
    }

    @Inject(method = "applyOnProjectileSpawned", at = @At("TAIL"))
    private void meow$riftStrike(ServerLevel level, ItemStack weapon, CallbackInfo ci) {
        if (!((Object) this instanceof AbstractArrow arrow)
            || !ShaftUpgrade.RIFT_STRIKE.active(arrow.getPickupItemStackOrigin())) return;
        var from = arrow.position();
        var velocity = arrow.getDeltaMovement();
        if (velocity.length() < ArrowParts.END_DROP_SPEED) return;
        var end = from.add(velocity.normalize().scale(32));
        var wall = level.clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, arrow));
        var until = wall.getLocation();
        var hit = ProjectileUtil.getEntityHitResult(level, arrow, from, until,
            arrow.getBoundingBox().expandTowards(until.subtract(from)).inflate(1), target ->
                target instanceof LivingEntity && target.isAlive() && !target.isSpectator() && canHitEntity(target));
        if (hit == null) return;
        var target = hit.getEntity();
        var top = new Vec3(target.getX(), target.getBoundingBox().maxY, target.getZ());
        var above = top.add(0, 1, 0);
        if (level.clip(new ClipContext(target.getBoundingBox().getCenter(), above, ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE, arrow)).getType() != HitResult.Type.MISS) return;
        level.sendParticles(ParticleTypes.PORTAL, from.x, from.y, from.z, 8, 0.1, 0.1, 0.1, 0.06);
        level.sendParticles(ParticleTypes.PORTAL, above.x, above.y, above.z, 12, 0.15, 0.2, 0.15, 0.06);
        arrow.setPos(top.add(0, 0.05, 0));
        arrow.setDeltaMovement(0, -velocity.length(), 0);
        hitTargetOrDeflectSelf(new EntityHitResult(target, top));
    }

    @Unique
    private boolean meow$unfletched() {
        if (!((Object) this instanceof AbstractArrow arrow)) return false;
        ArrowParts parts = ArrowParts.incomplete(arrow.getPickupItemStackOrigin());
        return parts != null && !parts.feathered;
    }

    @ModifyVariable(method = "getMovementToShoot", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float meow$launchSpeed(float speed) {
        if ((Object) this instanceof AbstractArrow arrow) {
            var special = dev.meow.fletching.FlightVane.of(arrow.getPickupItemStackOrigin());
            if (special != null && special.launchSpeed(arrow.level()) != 1) return speed * special.launchSpeed(arrow.level());
        }
        return meow$unfletched() ? speed * ArrowParts.UNFLETCHED_SPEED : speed;
    }

    @ModifyVariable(method = "getMovementToShoot", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float meow$launchSpread(float spread) {
        return meow$unfletched() ? spread * 2.0f : spread;
    }
}
