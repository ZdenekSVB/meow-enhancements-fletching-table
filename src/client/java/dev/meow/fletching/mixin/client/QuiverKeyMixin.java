package dev.meow.fletching.mixin.client;

import dev.meow.fletching.client.MeowFletchingClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The quiver cycle key over a quiver stored in an inventory screen switches that quiver's pocket. */
@Mixin(AbstractContainerScreen.class)
abstract class QuiverKeyMixin {
    @Shadow protected abstract SlotWidget getHoveredSlot();

    @Inject(method = "keyPressed", at = @At("RETURN"), cancellable = true)
    private void meow$cycleStoredQuiver(KeyEvent key, CallbackInfoReturnable<Boolean> callback) {
        if (callback.getReturnValueZ() || !MeowFletchingClient.CYCLE.matches(key)) return;
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        var inventory = player.getInventory();
        var hovered = getHoveredSlot();
        int target = MeowFletchingClient.quiverSlot(inventory, hovered == null ? null : hovered.slot());
        if (target != inventory.getSelectedSlot() && target != Inventory.SLOT_OFFHAND
            && MeowFletchingClient.cycleSlot(inventory, target, true)) callback.setReturnValue(true);
    }
}
