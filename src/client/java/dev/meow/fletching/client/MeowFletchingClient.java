package dev.meow.fletching.client;

import dev.meow.fletching.MeowFletching;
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
        MenuScreens.register(MeowFletching.MENU, FletchingScreen::new);
        NockedArrowAtlas.register();
        var mod = FabricLoader.getInstance().getModContainer(MeowFletching.ID).orElseThrow();
        for (String style : new String[]{"peeled", "bark"}) {
            ResourceLoader.registerBuiltinPack(Identifier.fromNamespaceAndPath(MeowFletching.ID, style), mod,
                Component.translatable("meow_fletching.pack." + style), PackActivationType.NORMAL);
        }
    }
}
