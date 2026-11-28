package dev.meow.fletching.mixin;

import dev.meow.fletching.ArrowAppearance;
import dev.meow.fletching.ArrowParts;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.projectile.ArrowEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ArrowEntity.class)
abstract class ArrowAppearanceMixin implements ArrowAppearance {
    @Unique private static final TrackedData<Byte> MEOW_PARTS =
        DataTracker.registerData(ArrowEntity.class, TrackedDataHandlerRegistry.BYTE);

    @Inject(method = "initDataTracker", at = @At("TAIL"))
    private void meow$track(DataTracker.Builder builder, CallbackInfo ci) {
        builder.add(MEOW_PARTS, (byte) 0);
    }

    // Vanilla reinitializes the arrow's color both on construction and when restoring its item from a save.
    @Inject(method = "initColor", at = @At("TAIL"))
    private void meow$syncAppearance(CallbackInfo ci) {
        var arrow = (ArrowEntity) (Object) this;
        if (!arrow.getWorld().isClient) {
            arrow.getDataTracker().set(MEOW_PARTS, ArrowParts.visualId(arrow.getItemStack()));
        }
    }

    public ArrowParts meow$visibleArrow() {
        return ArrowParts.fromVisualId(((ArrowEntity) (Object) this).getDataTracker().get(MEOW_PARTS));
    }
}
