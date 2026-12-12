package dev.meow.fletching.mixin.client;

import dev.meow.fletching.Quiver;
import dev.meow.fletching.client.MeowFletchingClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ScrollWheelHandler;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Alt + scroll over a quiver in any inventory screen (or over the pockets of an open quiver) picks its pocket.
 * Since MC 26.4 each slot is a widget that gets the scroll itself; the wheel state is shared, there is one mouse.
 */
@Mixin(SlotWidget.class)
abstract class QuiverScrollMixin {
    @Unique private static ScrollWheelHandler meow$wheel = new ScrollWheelHandler();
    @Unique private static int meow$lastSlot = Inventory.NOT_FOUND_INDEX;

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void meow$scrollQuiver(double x, double y, double horizontal, double vertical,
                                   CallbackInfoReturnable<Boolean> callback) {
        var client = Minecraft.getInstance();
        if (!client.hasAltDown()) {
            meow$lastSlot = Inventory.NOT_FOUND_INDEX;
            return;
        }
        var player = client.player;
        if (player == null || vertical == 0) return;
        var inventory = player.getInventory();
        int target = MeowFletchingClient.quiverSlot(inventory, ((SlotWidget) (Object) this).slot());
        if (target != meow$lastSlot) {
            meow$wheel = new ScrollWheelHandler();
            meow$lastSlot = target;
        }
        if (target < 0 || !Quiver.canCycle(inventory.getItem(target))) return;
        int steps = meow$wheel.onMouseScroll(0, vertical).y;
        if (steps == 0 || MeowFletchingClient.cycleSlot(inventory, target, steps < 0)) callback.setReturnValue(true);
    }
}
