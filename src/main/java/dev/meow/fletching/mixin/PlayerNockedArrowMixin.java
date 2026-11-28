package dev.meow.fletching.mixin;

import dev.meow.fletching.ArrowAppearance;
import dev.meow.fletching.ArrowParts;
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
