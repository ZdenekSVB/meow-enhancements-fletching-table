package dev.meow.fletching.client;

import dev.meow.fletching.MeowFletching;
import dev.meow.fletching.CycleQuiverPayload;
import dev.meow.fletching.CycleQuiverSlotPayload;
import dev.meow.fletching.Quiver;
import net.minecraft.client.Minecraft;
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

    @Override
    public void onInitializeClient() {
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(dev.meow.fletching.CrossbowPayload.TYPE,
            CrossbowPayloadRenderer::new);
        RangeSelectItemModelProperties.ID_MAPPER.put(
            Identifier.fromNamespaceAndPath(MeowFletching.ID, "quiver_arrow_count"), QuiverArrowCount.CODEC);
        var paintId = Identifier.fromNamespaceAndPath(MeowFletching.ID, "quiver_part");
        net.minecraft.client.color.item.ItemTintSources.ID_MAPPER.put(paintId, QuiverPartColor.CODEC);
        net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties.ID_MAPPER.put(paintId, QuiverPartColor.CODEC);
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            var parts = dev.meow.fletching.ArrowParts.appearance(stack.getItem());
            if (parts == null) return;
            var upgrades = dev.meow.fletching.ArrowInlays.of(stack);
            lines.add(Component.translatable("meow_fletching.inlay.recovery", upgrades.recovery(parts)).withStyle(net.minecraft.ChatFormatting.GRAY));
            if (stack.has(MeowFletching.BOOSTED_FLIGHT))
                lines.add(Component.translatable("item.meow_fletching.boosted_fletching").withStyle(net.minecraft.ChatFormatting.AQUA));
            if (!upgrades.expanded() && upgrades.effects().isEmpty()) return;
            lines.add(Component.translatable("meow_fletching.inlay.slots", upgrades.effects().size(), upgrades.capacity()).withStyle(net.minecraft.ChatFormatting.GRAY));
            for (var kind : dev.meow.fletching.ArrowInlays.Kind.values()) {
                int level = upgrades.level(kind);
                if (level > 0) lines.add(Component.translatable("meow_fletching.inlay." + kind.getSerializedName() + "." + level).withStyle(net.minecraft.ChatFormatting.AQUA));
            }
        });
        QuiverSettings.initialize();
        KeyMappingHelper.registerKeyMapping(CYCLE);
        ClientHotbarScrollEvents.ALLOW.register((inventory, current, next, horizontal, vertical) -> {
            if (vertical == 0 || !Minecraft.getInstance().hasAltDown() || !Quiver.canCycle(Quiver.find(inventory.player))
                || !ClientPlayNetworking.canSend(CycleQuiverSlotPayload.TYPE)) return true;
            ClientPlayNetworking.send(CycleQuiverSlotPayload.preferred(vertical < 0));
            previewTicks = 45;
            return false;
        });
        ClientTooltipComponentCallback.EVENT.register(component ->
            component instanceof Quiver.Preview contents ? new QuiverPreview(contents) : null);
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,
            Identifier.fromNamespaceAndPath(MeowFletching.ID, "quiver_selection"), (graphics, delta) -> {
                var client = Minecraft.getInstance();
                if (previewTicks == 0 || client.player == null || client.gui.screen() != null) return;
                var quiver = Quiver.find(client.player);
                if (quiver.isEmpty()) return;
                var contents = Quiver.Preview.of(quiver);
                var preview = new QuiverPreview(contents);
                int center = graphics.guiWidth() / 2, y = graphics.guiHeight() - 92;
                preview.draw(graphics, client.font, center - preview.getWidth(client.font) / 2, y);
                var ammo = contents.pockets().get(contents.selected());
                var name = ammo.isEmpty() ? Component.translatable("meow_fletching.quiver.empty_pocket") : ammo.getHoverName();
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
        MenuScreens.register(MeowFletching.MENU, FletchingScreen::new);
        MenuScreens.register(MeowFletching.QUIVER_MENU, QuiverScreen::new);
        NockedArrowAtlas.register();
        var mod = FabricLoader.getInstance().getModContainer(MeowFletching.ID).orElseThrow();
        for (String style : new String[]{"peeled", "bark"}) {
            ResourceLoader.registerBuiltinPack(Identifier.fromNamespaceAndPath(MeowFletching.ID, style), mod,
                Component.translatable("meow_fletching.pack." + style), PackActivationType.NORMAL);
        }
    }
}
