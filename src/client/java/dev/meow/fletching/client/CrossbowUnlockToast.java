package dev.meow.fletching.client;

import dev.meow.fletching.CrossbowUnlock;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class CrossbowUnlockToast implements Toast {
    private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("toast/advancement");
    private static final Component HEADER = Component.translatable("toast.meow_fletching.crossbow.unlocked");
    private final CrossbowUnlock unlock;
    private final ItemStack icon;
    private final Component reward;
    private final int width;
    private Visibility visibility = Visibility.SHOW;

    public CrossbowUnlockToast(CrossbowUnlock unlock, Font font) {
        this.unlock = unlock;
        icon = new ItemStack(unlock == CrossbowUnlock.TOOLS ? Items.IRON_PICKAXE : Items.DYE.blue());
        reward = unlock.rewardName();
        width = Math.max(DEFAULT_WIDTH, 36 + Math.max(font.width(HEADER), font.width(reward)));
    }

    @Override public Object getToken() { return unlock; }
    @Override public int width() { return width; }
    @Override public Visibility getWantedVisibility() { return visibility; }

    @Override
    public void update(ToastManager manager, long visibleTime) {
        visibility = visibleTime >= 5000 * manager.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, Font font, long visibleTime) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BACKGROUND, 0, 0, width, height());
        graphics.fakeItem(icon, 8, 8);
        graphics.text(font, HEADER, 30, 7, 0xFFFFFF55, false);
        graphics.text(font, reward, 30, 18, 0xFFFFFFFF, false);
    }
}
