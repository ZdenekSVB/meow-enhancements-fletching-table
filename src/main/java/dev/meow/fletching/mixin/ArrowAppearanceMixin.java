package dev.meow.fletching.mixin;

import dev.meow.fletching.ArrowAppearance;
import dev.meow.fletching.ArrowParts;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Arrow.class)
abstract class ArrowAppearanceMixin implements ArrowAppearance {
    @Unique private static final EntityDataAccessor<Byte> MEOW_PARTS =
        SynchedEntityData.defineId(Arrow.class, EntityDataSerializers.BYTE);

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void meow$track(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(MEOW_PARTS, (byte) 0);
    }

    // Vanilla reinitializes the arrow's color both on construction and when restoring its item from a save.
    @Inject(method = "updateColor", at = @At("TAIL"))
    private void meow$syncAppearance(CallbackInfo ci) {
        var arrow = (Arrow) (Object) this;
        if (!arrow.level().isClientSide()) {
            arrow.getEntityData().set(MEOW_PARTS, ArrowParts.visualId(arrow.getPickupItemStackOrigin()));
            var parts = meow$visibleArrow();
            if (parts != null && parts.body == ArrowParts.Body.END) arrow.setNoGravity(true);
        }
    }

    public ArrowParts meow$visibleArrow() {
        return ArrowParts.fromVisualId(((Arrow) (Object) this).getEntityData().get(MEOW_PARTS));
    }
}
