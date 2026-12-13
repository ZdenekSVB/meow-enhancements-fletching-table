package dev.meow.fletching.compat;

import com.misterpemodder.shulkerboxtooltip.api.PreviewContext;
import com.misterpemodder.shulkerboxtooltip.api.ShulkerBoxTooltipApi;
import com.misterpemodder.shulkerboxtooltip.api.provider.PreviewProvider;
import com.misterpemodder.shulkerboxtooltip.api.provider.PreviewProviderRegistry;
import dev.meow.fletching.MeowFletching;
import dev.meow.fletching.Quiver;
import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * Shulker Box Tooltip: quivers show their pockets in its preview window (it then replaces our own tooltip
 * preview), with the pocket the bow draws from selected.
 */
public final class ShulkerBoxTooltipPlugin implements ShulkerBoxTooltipApi {
    @Override
    public void registerProviders(PreviewProviderRegistry registry) {
        registry.register(Identifier.fromNamespaceAndPath(MeowFletching.ID, "quiver"), new QuiverProvider(),
            MeowFletching.QUIVER, MeowFletching.COPPER_QUIVER, MeowFletching.GOLD_QUIVER, MeowFletching.EMERALD_QUIVER,
            MeowFletching.ECHO_QUIVER);
    }

    static final class QuiverProvider implements PreviewProvider {
        @Override
        public boolean shouldDisplay(PreviewContext context) {
            return getInventory(context).stream().anyMatch(stack -> !stack.isEmpty());
        }

        @Override
        public List<ItemStack> getInventory(PreviewContext context) {
            return Quiver.Preview.of(context.stack()).pockets();
        }

        @Override
        public int getInventoryMaxSize(PreviewContext context) { return Quiver.slots(context.stack()); }

        @Override
        public int getSelectedSlot(PreviewContext context) {
            return Quiver.slots(context.stack()) > 1 ? Quiver.Preview.of(context.stack()).selected() : -1;
        }

        @Override
        public int getMaxRowSize(PreviewContext context) { return Math.min(4, Quiver.slots(context.stack())); }
    }
}
