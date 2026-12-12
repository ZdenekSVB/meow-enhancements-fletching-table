package dev.meow.fletching.client;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import dev.meow.fletching.MeowFletching;
import dev.meow.fletching.CycleQuiverPayload;
import dev.meow.fletching.CycleQuiverSlotPayload;
import dev.meow.fletching.Quiver;
import dev.meow.fletching.PocketOrder;
import net.minecraft.client.Minecraft;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.TooltipDisplay;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.client.player.ClientHotbarScrollEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public final class MeowFletchingClient implements ClientModInitializer {
    public static final KeyMapping CYCLE = new KeyMapping("key.meow_fletching.cycle_quiver",
        InputConstants.KEY_V, KeyMapping.Category.GAMEPLAY);
    private int previewTicks;

    public static boolean cycleSlot(Inventory inventory, int slot, boolean forward) {
        if (slot < 0 || !Quiver.canCycle(inventory.getItem(slot))
            || !ClientPlayNetworking.canSend(CycleQuiverSlotPayload.TYPE)) return false;
        ClientPlayNetworking.send(new CycleQuiverSlotPayload(slot, forward));
        return true;
    }

    /** The inventory slot of the quiver a screen slot stands for, or NOT_FOUND_INDEX. */
    public static int quiverSlot(Inventory inventory, net.minecraft.world.inventory.Slot slot) {
        if (slot == null || !slot.isActive()) return Inventory.NOT_FOUND_INDEX;
        if (inventory.player.containerMenu instanceof dev.meow.fletching.QuiverMenu menu && slot.index < menu.pocketCount())
            return menu.inventorySlot();
        var stack = slot.getItem();
        if (!Quiver.isQuiver(stack)) return Inventory.NOT_FOUND_INDEX;
        if (inventory.getItem(Inventory.SLOT_OFFHAND) == stack) return Inventory.SLOT_OFFHAND;
        return inventory.getNonEquipmentItems().indexOf(stack);
    }

    @Override
    public void onInitializeClient() {
        // MC 26.4 keeps renderers, item model properties and menu screens in client registries.
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER,
            BuiltInRegistries.ENTITY_TYPE.getKey(dev.meow.fletching.CrossbowPayload.TYPE),
            (net.minecraft.client.renderer.entity.EntityRendererProvider<dev.meow.fletching.CrossbowPayload>) CrossbowPayloadRenderer::new);
        Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE,
            Identifier.fromNamespaceAndPath(MeowFletching.ID, "quiver_arrow_count"), QuiverArrowCount.CODEC);
        var paintId = Identifier.fromNamespaceAndPath(MeowFletching.ID, "quiver_part");
        Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, paintId, QuiverPartColor.CODEC);
        Registry.register(BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, paintId, QuiverPartColor.CODEC);
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            ArrowTooltip.append(stack, lines);
            if (Quiver.isQuiver(stack)
                && stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT).shows(DataComponents.CONTAINER)) {
                lines.add(QuiverPreview.selectionMode(Quiver.order(stack)).withStyle(ChatFormatting.GRAY));
            }
        });
        QuiverSettings.initialize();
        KeyMappingHelper.registerKeyMapping(CYCLE);
        ClientHotbarScrollEvents.ALLOW.register((inventory, current, next, horizontal, vertical) -> {
            if (vertical == 0 || !Minecraft.getInstance().hasAltDown()) return true;
            var quiver = Quiver.find(inventory.player);
            if (quiver.isEmpty()) return true;
            if (Quiver.order(quiver) != PocketOrder.MANUAL) {
                previewTicks = 45;
                return false;
            }
            if (!Quiver.canCycle(quiver) || !ClientPlayNetworking.canSend(CycleQuiverSlotPayload.TYPE)) return true;
            ClientPlayNetworking.send(CycleQuiverSlotPayload.preferred(vertical < 0));
            previewTicks = 45;
            return false;
        });
        ClientTooltipComponentCallback.EVENT.register(component ->
            component instanceof Quiver.Preview contents ? new QuiverPreview(contents) : null);
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,
            Identifier.fromNamespaceAndPath(MeowFletching.ID, "quiver_selection"), graphics -> {
                var client = Minecraft.getInstance();
                if (previewTicks == 0 || client.player == null || client.gui.screen() != null) return;
                var quiver = Quiver.find(client.player);
                if (quiver.isEmpty()) return;
                var contents = Quiver.Preview.of(quiver);
                var preview = new QuiverPreview(contents);
                int center = graphics.guiWidth() / 2, y = graphics.guiHeight() - 92;
                preview.draw(graphics, client.font, center - preview.getWidth(client.font) / 2, y);
                var mode = Quiver.order(quiver);
                if (mode != PocketOrder.MANUAL) {
                    graphics.centeredText(client.font, QuiverPreview.selectionMode(mode), center, y - 11, 0xFFF5DDA8);
                    return;
                }
                var ammo = contents.pockets().get(contents.selected());
                var name = ammo.isEmpty() ? Component.translatable("meow_fletching.quiver.empty_pocket") : ammo.getHoverName();
                graphics.centeredText(client.font, QuiverPreview.selectionMode(mode), center, y - 22, 0xFFF5DDA8);
                graphics.centeredText(client.font, name, center, y - 11, 0xFFFFFFFF);
            });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) previewTicks = 0;
            else if (previewTicks > 0) previewTicks--;
            while (CYCLE.consumeClick()) {
                if (client.player != null && client.gui.screen() == null
                    && Quiver.heldSlot(client.player.getInventory()) == Inventory.NOT_FOUND_INDEX
                    && Quiver.canCycle(Quiver.find(client.player))
                    && ClientPlayNetworking.canSend(CycleQuiverPayload.TYPE)) {
                    ClientPlayNetworking.send(CycleQuiverPayload.INSTANCE);
                    previewTicks = 45;
                }
            }
        });
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(MeowFletching.MENU),
            (MenuScreens.ScreenConstructor<dev.meow.fletching.FletchingMenu, FletchingScreen>) FletchingScreen::new);
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(MeowFletching.QUIVER_MENU),
            (MenuScreens.ScreenConstructor<dev.meow.fletching.QuiverMenu, QuiverScreen>) QuiverScreen::new);
        NockedArrowAtlas.register();
        var mod = FabricLoader.getInstance().getModContainer(MeowFletching.ID).orElseThrow();
        for (String style : new String[]{"peeled", "bark"}) {
            ResourceLoader.registerBuiltinPack(Identifier.fromNamespaceAndPath(MeowFletching.ID, style), mod,
                Component.translatable("meow_fletching.pack." + style), PackActivationType.NORMAL);
        }
    }
}
