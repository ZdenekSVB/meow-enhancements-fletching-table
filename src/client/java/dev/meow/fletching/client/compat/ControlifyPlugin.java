package dev.meow.fletching.client.compat;

import dev.isxander.controlify.api.ControlifyEntrypoint;
import dev.isxander.controlify.api.screenop.ScreenBehaviour;
import dev.isxander.controlify.api.screenop.ScreenopEvents;
import dev.isxander.controlify.api.screenop.SnapPoint;
import dev.meow.fletching.client.FletchingScreen;

/**
 * Controlify: slots, tabs and buttons already work with a gamepad, and our key mappings (switching quiver
 * pockets) are proxied to controller actions automatically. This adds snap points for the wooden controls and
 * the inlay note of the fletching table, so the virtual cursor stops on them like on slots.
 */
public final class ControlifyPlugin implements ControlifyEntrypoint {
    @Override
    public void onControlifyInitialize() {
        ScreenopEvents.REGISTER_SCREEN_BEHAVIOURS.subscribeForever(registry ->
            registry.register(FletchingScreen.class, context -> new ScreenBehaviour() {
                @Override
                public void collectSnapPoints(java.util.function.Consumer<SnapPoint> sink, Runnable next) {
                    next.run();
                    for (int[] point : context.screen().snapPoints()) sink.accept(new SnapPoint(point[0], point[1], 12));
                }
            }));
    }
}
