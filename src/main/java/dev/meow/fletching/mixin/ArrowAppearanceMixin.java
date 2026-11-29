package dev.meow.fletching.mixin;

import dev.meow.fletching.ArrowAppearance;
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

    @Unique private static final EntityDataAccessor<Byte> MEOW_PRISMARINE =
        SynchedEntityData.defineId(Arrow.class, EntityDataSerializers.BYTE);

    protected ArrowAppearanceMixin(EntityType<? extends AbstractArrow> type, Level level) {
        super(type, level);
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void meow$track(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(MEOW_PRISMARINE, (byte) 0);
        builder.define(MEOW_PARTS, (byte) 0);
        builder.define(MEOW_CROSSWIND, false);
    }

    // Vanilla reinitializes the arrow's color both on construction and when restoring its item from a save.
    @Inject(method = "updateColor", at = @At("TAIL"))
    private void meow$syncAppearance(CallbackInfo ci) {
        if (!level().isClientSide()) {
            var stack = getPickupItemStackOrigin();
            getEntityData().set(MEOW_PRISMARINE, (byte) dev.meow.fletching.ArrowInlays.of(stack).level(dev.meow.fletching.ArrowInlays.Kind.PRISMARINE));
            getEntityData().set(MEOW_PARTS, ArrowParts.visualId(stack));
            getEntityData().set(MEOW_CROSSWIND, ShaftUpgrade.CROSSWIND.active(stack));
            var parts = meow$visibleArrow();
            if (parts != null && parts.body == ArrowParts.Body.END) setNoGravity(true);
        }
    }

    @Override
    protected float getWaterInertia() {
        return switch (getEntityData().get(MEOW_PRISMARINE)) {
            case 1 -> getAirDrag();
            case 2 -> 0.999f;
            default -> super.getWaterInertia();
        };
    }

    @Override
    protected double getDefaultGravity() {
        double gravity = super.getDefaultGravity();
        return getEntityData().get(MEOW_CROSSWIND) ? gravity * 0.5 : gravity;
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
