package dev.meow.fletching.mixin;

import dev.meow.fletching.ArrowAppearance;
import dev.meow.fletching.FletchingConfig;
import dev.meow.fletching.FlightVane;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import dev.meow.fletching.ArrowGlow;
import dev.meow.fletching.ArrowParts;
import dev.meow.fletching.ShaftUpgrade;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Arrow.class)
abstract class ArrowAppearanceMixin extends AbstractArrow implements ArrowAppearance {
    @Unique private static final EntityDataAccessor<Byte> MEOW_PARTS =
        SynchedEntityData.defineId(Arrow.class, EntityDataSerializers.BYTE);
    @Unique private static final EntityDataAccessor<Boolean> MEOW_CROSSWIND =
        SynchedEntityData.defineId(Arrow.class, EntityDataSerializers.BOOLEAN);

    @Unique private static final EntityDataAccessor<Boolean> MEOW_EMBER =
        SynchedEntityData.defineId(Arrow.class, EntityDataSerializers.BOOLEAN);

    @Unique private static final EntityDataAccessor<Byte> MEOW_VANE =
        SynchedEntityData.defineId(Arrow.class, EntityDataSerializers.BYTE);

    protected ArrowAppearanceMixin(EntityType<? extends AbstractArrow> type, Level level) {
        super(type, level);
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void meow$track(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(MEOW_VANE, (byte) 0);
        builder.define(MEOW_PARTS, (byte) 0);
        builder.define(MEOW_CROSSWIND, false);
        builder.define(MEOW_EMBER, false);
    }

    // Vanilla reinitializes the arrow's color both on construction and when restoring its item from a save.
    @Inject(method = "updateColor", at = @At("TAIL"))
    private void meow$syncAppearance(CallbackInfo ci) {
        if (!level().isClientSide()) {
            var stack = getPickupItemStackOrigin();
            var special = FlightVane.of(stack);
            getEntityData().set(MEOW_VANE, (byte) (special == null ? 0 : special.id()));
            getEntityData().set(MEOW_PARTS, ArrowParts.visualId(stack));
            getEntityData().set(MEOW_CROSSWIND, ShaftUpgrade.CROSSWIND.active(stack));
            getEntityData().set(MEOW_EMBER, ShaftUpgrade.EMBER_TRAIL.active(stack));
            var parts = meow$visibleArrow();
            if (parts != null && parts.body == ArrowParts.Body.END) setNoGravity(true);
        }
    }

    @Override
    protected float getWaterInertia() {
        return meow$vane() == FlightVane.TIDE ? getAirDrag() : super.getWaterInertia();
    }

    @Override
    protected double getDefaultGravity() {
        double gravity = super.getDefaultGravity();
        if (meow$vane() == FlightVane.PHANTOM && FlightVane.PHANTOM.active()) gravity *= FletchingConfig.gameplay().phantomGravity();
        return getEntityData().get(MEOW_CROSSWIND) ? gravity * 0.5 : gravity;
    }

    @Override
    public int meow$glow() {
        if (isInWater()) return 0;
        var parts = meow$visibleArrow();
        int glow = parts != null && parts.body == ArrowParts.Body.BLAZE ? ArrowGlow.shaft(getEntityData().get(MEOW_EMBER)) : 0;
        return meow$vane() == FlightVane.BLAZE ? Math.max(glow, ArrowGlow.BLAZE_VANE) : glow;
    }

    @Unique private boolean meow$heated;
    @Unique private int meow$flightTicks;

    @Unique
    private FlightVane meow$vane() {
        return FlightVane.byId(getEntityData().get(MEOW_VANE));
    }

    @Override
    public float meow$vaneBoost() {
        var special = meow$vane();
        if (special == null) return 1;
        return special.launchSpeed(level()) * (meow$heated ? FletchingConfig.gameplay().speedMultiplier() : 1);
    }

    // Both sides run the same steering so the client does not snap back each time the server corrects it.
    @Inject(method = "tick", at = @At("HEAD"))
    private void meow$vaneFlight(CallbackInfo ci) {
        var special = meow$vane();
        if (special == null || isInGround() || !special.active()) return;
        if (special == FlightVane.MAGMA && !meow$heated && isOnFire()) {
            meow$heated = true;
            setDeltaMovement(getDeltaMovement().scale(FletchingConfig.gameplay().speedMultiplier()));
        }
        if (special == FlightVane.SHULKER && ++meow$flightTicks > 2) meow$home();
    }

    @Unique
    private void meow$home() {
        var velocity = getDeltaMovement();
        double speed = velocity.length();
        if (speed < 0.3) return;
        var direction = velocity.scale(1 / speed);
        var from = position();
        LivingEntity best = null;
        var settings = FletchingConfig.gameplay();
        double nearest = settings.shulkerRange;
        for (var target : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(settings.shulkerRange),
                target -> target instanceof Enemy && target.isAlive() && !target.isSpectator() && target != getOwner())) {
            var to = target.getBoundingBox().getCenter().subtract(from);
            double distance = to.length();
            if (distance < 0.01 || distance >= nearest || to.scale(1 / distance).dot(direction) < 0.6) continue;
            nearest = distance;
            best = target;
        }
        if (best == null) return;
        var toward = best.getBoundingBox().getCenter().subtract(from).normalize();
        setDeltaMovement(direction.add(toward.subtract(direction).scale(settings.shulkerTurnRate())).normalize().scale(speed));
        if (level().isClientSide() && FletchingConfig.local().client.vaneParticles && tickCount % 3 == 0) level().addParticle(ParticleTypes.END_ROD, getX(), getY(), getZ(), 0, 0, 0);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void meow$windTrail(CallbackInfo ci) {
        if (level().isClientSide() && getEntityData().get(MEOW_CROSSWIND) && !isInGround() && (tickCount & 1) == 0) {
            level().addParticle(ParticleTypes.SMALL_GUST, getX(), getY(), getZ(), 0, 0, 0);
        }
    }

    public ArrowParts meow$visibleArrow() {
        return ArrowParts.fromVisualId(getEntityData().get(MEOW_PARTS));
    }
}
