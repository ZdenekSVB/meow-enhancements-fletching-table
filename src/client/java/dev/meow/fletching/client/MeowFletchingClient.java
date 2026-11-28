package dev.meow.fletching.client;

import dev.meow.fletching.MeowFletching;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class MeowFletchingClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        HandledScreens.register(MeowFletching.MENU, FletchingScreen::new);
        NockedArrowAtlas.register();
        ArrowVisuals.register();
        var mod = FabricLoader.getInstance().getModContainer(MeowFletching.ID).orElseThrow();
        for (String style : new String[]{"peeled", "bark"}) {
            ResourceManagerHelper.registerBuiltinResourcePack(Identifier.of(MeowFletching.ID, style), mod,
                Text.translatable("meow_fletching.pack." + style), ResourcePackActivationType.NORMAL);
        }
    }
}
