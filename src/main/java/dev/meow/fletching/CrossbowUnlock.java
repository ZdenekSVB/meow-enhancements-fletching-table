package dev.meow.fletching;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public enum CrossbowUnlock {
    TOOLS("two_birds_one_arrow", "tools"),
    DYES("whos_the_pillager_now", "dyes");

    public interface ClientProgress {
        boolean meow$hasAdvancement(Identifier id);
    }

    private final Identifier id;
    private final String key;

    CrossbowUnlock(String name, String key) {
        id = Identifier.withDefaultNamespace("adventure/" + name);
        this.key = key;
    }

    public static CrossbowUnlock forAdvancement(Identifier id) {
        for (var unlock : values()) {
            if (unlock.id.equals(id)) return unlock;
        }
        return null;
    }

    public static CrossbowUnlock missing(Player player, ItemStack ammo) {
        CrossbowUnlock needed;
        if (CrossbowPayload.isTool(ammo)) needed = TOOLS;
        else if (ammo.has(DataComponents.DYE)) needed = DYES;
        else return null;
        return needed.isComplete(player) ? null : needed;
    }

    private boolean isComplete(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            var advancement = serverPlayer.level().getServer().getAdvancements().get(id);
            return advancement != null && serverPlayer.getAdvancements().getOrStartProgress(advancement).isDone();
        }
        return player instanceof ClientProgress progress && progress.meow$hasAdvancement(id);
    }

    public Component rewardName() {
        return Component.translatable("toast.meow_fletching.crossbow." + key);
    }

    public void showHint(ServerPlayer player) {
        player.sendOverlayMessage(Component.translatable("hint.meow_fletching.crossbow." + key));
    }
}
