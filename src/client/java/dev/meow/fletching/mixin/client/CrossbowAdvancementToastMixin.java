package dev.meow.fletching.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import dev.meow.fletching.CrossbowUnlock;
import dev.meow.fletching.client.CrossbowUnlockToast;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.network.protocol.game.ClientboundUpdateAdvancementsPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientAdvancements.class)
abstract class CrossbowAdvancementToastMixin {
    // Vanilla reaches this call only for personal completions, never on the initial progress sync.
    @Inject(method = "update", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/client/gui/components/toasts/ToastManager;addToast(Lnet/minecraft/client/gui/components/toasts/Toast;)V"))
    private void meow$showReward(ClientboundUpdateAdvancementsPacket packet, CallbackInfo ci, @Local AdvancementNode node) {
        var unlock = CrossbowUnlock.forAdvancement(node.holder().id());
        if (unlock == null) return;
        var client = Minecraft.getInstance();
        client.gui.toastManager().addToast(new CrossbowUnlockToast(unlock, client.font));
    }
}
