package dev.meow.fletching.client;

import dev.meow.fletching.MeowFletching;
import dev.meow.fletching.CycleQuiverPayload;
import dev.meow.fletching.Quiver;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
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
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (cycle.consumeClick()) {
                if (client.player != null && client.gui.screen() == null && ClientPlayNetworking.canSend(CycleQuiverPayload.TYPE))
                    ClientPlayNetworking.send(CycleQuiverPayload.INSTANCE);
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
