package dev.meow.fletching.client.compat;

import mcp.mobius.waila.api.IBlockAccessor;
import mcp.mobius.waila.api.IBlockComponentProvider;
import mcp.mobius.waila.api.IClientRegistrar;
import mcp.mobius.waila.api.IEntityAccessor;
import mcp.mobius.waila.api.IEntityComponentProvider;
import mcp.mobius.waila.api.IPluginConfig;
import mcp.mobius.waila.api.ITooltip;
import mcp.mobius.waila.api.IWailaClientPlugin;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;

/** WTHIT (listed in waila_plugins.json): the same lines as the Jade plugin. */
public final class WthitPlugin implements IWailaClientPlugin {
    @Override
    public void register(IClientRegistrar registrar) {
        registrar.body(Table.INSTANCE, Block.class);
        registrar.body(StuckArrows.INSTANCE, Mob.class);
    }

    enum Table implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendBody(ITooltip tooltip, IBlockAccessor accessor, IPluginConfig config) {
            BenchTooltip.table(accessor.getWorld(), accessor.getPosition()).forEach(tooltip::addLine);
        }
    }

    enum StuckArrows implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendBody(ITooltip tooltip, IEntityAccessor accessor, IPluginConfig config) {
            BenchTooltip.stuckArrows(accessor.getEntity()).forEach(tooltip::addLine);
        }
    }
}
