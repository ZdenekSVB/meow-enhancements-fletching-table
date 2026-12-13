package dev.meow.fletching.mixin.client;

import dev.meow.fletching.Quiver;
import dev.meow.fletching.client.MeowFletchingClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Alt + scroll over a quiver goes to the quiver before anything else sees the wheel. Inventory mods that move
 * items with the wheel (Item Scroller through malilib, which listens at the start of onScroll) would otherwise
 * take an arrow out of the pocket while the pocket switches. Without Alt, or away from a quiver, nothing changes.
 */
@Mixin(MouseHandler.class)
abstract class QuiverScrollFirstMixin {
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void meow$quiverFirst(long window, double horizontal, double vertical, CallbackInfo callback) {
        var client = Minecraft.getInstance();
        if (vertical == 0 || window != client.getWindow().handle() || client.player == null || !client.hasAltDown()) return;
        if (!(client.gui.screen() instanceof AbstractContainerScreen<?> screen)) return;
        var hovered = ((HoveredSlotAccessor) screen).meow$hoveredSlot();
        if (hovered == null) return;
        var inventory = client.player.getInventory();
        int target = MeowFletchingClient.quiverSlot(inventory, hovered.slot());
        // Automatic pockets ignore the wheel, but it must still not reach the inventory mods.
        if (target < 0 || !Quiver.isQuiver(inventory.getItem(target))) return;
        double x = ((MouseHandler) (Object) this).getScaledXPos(client.getWindow());
        double y = ((MouseHandler) (Object) this).getScaledYPos(client.getWindow());
        hovered.mouseScrolled(x, y, horizontal, vertical);
        callback.cancel();
    }
}
