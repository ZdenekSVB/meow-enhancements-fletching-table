package dev.meow.fletching.mixin;

import dev.meow.fletching.ArrowAppearance;
import dev.meow.fletching.ArrowParts;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
abstract class PlayerNockedArrowMixin implements ArrowAppearance {
    @Unique private static final TrackedData<Byte> MEOW_NOCKED =
        DataTracker.registerData(PlayerEntity.class, TrackedDataHandlerRegistry.BYTE);

    @Inject(method = "initDataTracker", at = @At("TAIL"))
    private void meow$track(DataTracker.Builder builder, CallbackInfo ci) {
        builder.add(MEOW_NOCKED, (byte) 0);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void meow$syncNockedArrow(CallbackInfo ci) {
        var player = (PlayerEntity) (Object) this;
        if (player.getWorld().isClient) return;
        ItemStack active = player.getActiveItem();
        byte id = active.isOf(Items.BOW) ? ArrowParts.visualId(player.getProjectileType(active)) : 0;
        player.getDataTracker().set(MEOW_NOCKED, id);
    }

    public ArrowParts meow$visibleArrow() {
        return ArrowParts.fromVisualId(((PlayerEntity) (Object) this).getDataTracker().get(MEOW_NOCKED));
    }
}
