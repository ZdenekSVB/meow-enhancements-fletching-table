package dev.meow.fletching.client;

import dev.meow.fletching.MeowFletching;
import dev.meow.fletching.CycleQuiverPayload;
import dev.meow.fletching.Quiver;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class MeowFletchingClient implements ClientModInitializer {
    private int previewTicks;

    @Override
    public void onInitializeClient() {
        var cycle = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.meow_fletching.cycle_quiver",
            InputConstants.KEY_V, KeyMapping.Category.GAMEPLAY));
        ItemTooltipCallback.EVENT.register((stack, context, flags, lines) -> {
            if (!Quiver.isQuiver(stack)) return;
            lines.add(Component.translatable("meow_fletching.quiver.layout", Quiver.slots(stack), Quiver.capacity(stack))
                .withStyle(ChatFormatting.GRAY));
            if (Quiver.slots(stack) > 1) {
                lines.add(Component.translatable("meow_fletching.quiver.key", Component.keybind("key.meow_fletching.cycle_quiver"))
                    .withStyle(ChatFormatting.GRAY));
            }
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
            while (cycle.consumeClick()) {
                if (client.player != null && client.gui.screen() == null && !Quiver.find(client.player).isEmpty()
                    && ClientPlayNetworking.canSend(CycleQuiverPayload.TYPE)) {
                    ClientPlayNetworking.send(CycleQuiverPayload.INSTANCE);
                    previewTicks = 45;
                }
            }
        });
        MenuScreens.register(MeowFletching.MENU, FletchingScreen::new);
        NockedArrowAtlas.register();
        var mod = FabricLoader.getInstance().getModContainer(MeowFletching.ID).orElseThrow();
        for (String style : new String[]{"peeled", "bark"}) {
            ResourceLoader.registerBuiltinPack(Identifier.fromNamespaceAndPath(MeowFletching.ID, style), mod,
                Component.translatable("meow_fletching.pack." + style), PackActivationType.NORMAL);
        }
    }
}
