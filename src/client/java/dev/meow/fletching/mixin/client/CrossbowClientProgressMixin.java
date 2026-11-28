package dev.meow.fletching.mixin.client;

import dev.meow.fletching.CrossbowUnlock;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(LocalPlayer.class)
abstract class CrossbowClientProgressMixin implements CrossbowUnlock.ClientProgress {
    @Override
    public boolean meow$hasAdvancement(Identifier id) {
        var advancements = ((LocalPlayer) (Object) this).connection.getAdvancements();
        var holder = advancements.get(id);
        var progress = holder == null ? null : advancements.progress().get(holder);
        return progress != null && progress.isDone();
    }
}
