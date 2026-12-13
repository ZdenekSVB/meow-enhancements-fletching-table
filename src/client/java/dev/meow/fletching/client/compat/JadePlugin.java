package dev.meow.fletching.client.compat;

import dev.meow.fletching.MeowFletching;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Jade (entry point "jade"): what is in the fletching table under the crosshair, and arrows stuck in a mob. */
@WailaPlugin(MeowFletching.ID)
public final class JadePlugin implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Table.INSTANCE, Block.class);
        registration.registerEntityComponent(StuckArrows.INSTANCE, Mob.class);
    }

    enum Table implements IBlockComponentProvider {
        INSTANCE;

        private static final Identifier UID = Identifier.fromNamespaceAndPath(MeowFletching.ID, "table");

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            BenchTooltip.table(accessor.getLevel(), accessor.getPosition()).forEach(tooltip::add);
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }

    enum StuckArrows implements IEntityComponentProvider {
        INSTANCE;

        private static final Identifier UID = Identifier.fromNamespaceAndPath(MeowFletching.ID, "stuck_arrows");

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            BenchTooltip.stuckArrows(accessor.getEntity()).forEach(tooltip::add);
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }
}
