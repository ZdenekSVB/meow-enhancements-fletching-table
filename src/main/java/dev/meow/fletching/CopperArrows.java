package dev.meow.fletching;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class CopperArrows {
    public static void onImpact(ServerLevel level, AbstractArrow arrow, HitResult hit) {
        if (hit instanceof BlockHitResult block) {
            if (ShaftUpgrade.REDSTONE_PULSE.active(arrow.getPickupItemStackOrigin())
                && arrow.mayInteract(level, block.getBlockPos())) RedstonePulse.trigger(level, block.getBlockPos());
            return;
        }
        if (!(hit instanceof EntityHitResult)) return;
        var contact = hit.getLocation();
        int chance = strikeChance(level, BlockPos.containing(contact));
        if (chance == 0 || arrow.getRandom().nextInt(100) >= chance) return;
        var bolt = new LightningBolt(EntityTypes.LIGHTNING_BOLT, level);
        bolt.setPos(contact);
        if (arrow.getOwner() instanceof ServerPlayer player) bolt.setCause(player);
        level.addFreshEntity(bolt);
    }

    static int strikeChance(ServerLevel level, BlockPos pos) {
        if (!level.canHaveWeather() || !level.canSeeSky(pos)
            || level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) > pos.getY()) return 0;
        var precipitation = level.precipitationAt(pos);
        if (precipitation == Biome.Precipitation.NONE) return 5;
        if (level.isThundering()) return 50;
        return precipitation == Biome.Precipitation.SNOW ? 15 : 35;
    }
}
