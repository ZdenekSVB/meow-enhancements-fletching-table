package dev.meow.fletching.mixin.client;

import dev.meow.fletching.Quiver;
import dev.meow.fletching.QuiverMenu;
import dev.meow.fletching.client.MeowFletchingClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ScrollWheelHandler;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
abstract class QuiverScrollMixin {
    @Shadow protected Slot hoveredSlot;
    @Shadow private Slot getHoveredSlot(double x, double y) { throw new AssertionError(); }
    @Unique private ScrollWheelHandler meow$wheel = new ScrollWheelHandler();
    @Unique private int meow$lastSlot = Inventory.NOT_FOUND_INDEX;

    @Unique private int meow$target(Inventory inventory, Slot slot) {
        if (slot == null || !slot.isActive()) return Inventory.NOT_FOUND_INDEX;
        if (inventory.player.containerMenu instanceof QuiverMenu menu && slot.index < menu.pocketCount())
            return menu.inventorySlot();
        var stack = slot.getItem();
        if (!Quiver.isQuiver(stack)) return Inventory.NOT_FOUND_INDEX;
        if (inventory.getItem(Inventory.SLOT_OFFHAND) == stack) return Inventory.SLOT_OFFHAND;
        return inventory.getNonEquipmentItems().indexOf(stack);
    }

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
        int target = meow$target(inventory, getHoveredSlot(x, y));
        if (target != meow$lastSlot) {
            meow$wheel = new ScrollWheelHandler();
            meow$lastSlot = target;
        }
        if (target < 0 || !Quiver.canCycle(inventory.getItem(target))) return;
        int steps = meow$wheel.onMouseScroll(0, vertical).y;
        if (steps == 0 || MeowFletchingClient.cycleSlot(inventory, target, steps < 0)) callback.setReturnValue(true);
    }

    @Inject(method = "keyPressed", at = @At("RETURN"), cancellable = true)
    private void meow$cycleStoredQuiver(KeyEvent key, CallbackInfoReturnable<Boolean> callback) {
        if (callback.getReturnValueZ() || !MeowFletchingClient.CYCLE.matches(key)) return;
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        var inventory = player.getInventory();
        int target = meow$target(inventory, hoveredSlot);
        if (target != inventory.getSelectedSlot() && target != Inventory.SLOT_OFFHAND
            && MeowFletchingClient.cycleSlot(inventory, target, true)) callback.setReturnValue(true);
    }
}
