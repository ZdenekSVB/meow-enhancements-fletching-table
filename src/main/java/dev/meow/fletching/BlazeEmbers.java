package dev.meow.fletching;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class BlazeEmbers {
    private static final AttachmentType<List<Ember>> FALLING = AttachmentRegistry.create(
        Identifier.fromNamespaceAndPath(MeowFletching.ID, "falling_embers"));

    static void initialize() {
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            var embers = level.getAttached(FALLING);
            if (embers == null) return;
            embers.removeIf(ember -> ember.advance(level));
            if (embers.isEmpty()) level.removeAttached(FALLING);
        });
    }

    // Carry the fractional distance across ticks, including segments split by piercing hits.
    public static double trail(ServerLevel level, AbstractArrow arrow, Vec3 from, Vec3 to, double remainder) {
        double length = from.distanceTo(to);
        for (double distance = 1 - remainder; distance <= Math.min(length, 64); distance++) {
            if (arrow.getRandom().nextInt(5) != 0) continue;
            Vec3 point = from.lerp(to, distance / length);
            var pos = BlockPos.containing(point);
            if (level.isLoaded(pos) && level.getFluidState(pos).isEmpty() && !level.isRainingAt(pos))
                level.getAttachedOrCreate(FALLING, ArrayList::new).add(new Ember(arrow, point));
        }
        return (length + remainder) % 1;
    }

    private static final class Ember {
        final AbstractArrow arrow;
        Vec3 point;
        int ticks;

        Ember(AbstractArrow arrow, Vec3 point) {
            this.arrow = arrow;
            this.point = point;
        }

        boolean advance(ServerLevel level) {
            Vec3 next = point.add(0, -0.25, 0);
            var pos = BlockPos.containing(next);
            if (!level.isLoaded(pos) || level.isRainingAt(pos)) return true;
            level.sendParticles(ParticleTypes.SMALL_FLAME, point.x, point.y, point.z, 1, 0, 0, 0, 0);
            var hit = level.clip(new ClipContext(point, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, arrow));
            if (hit.getType() == HitResult.Type.BLOCK) {
                var surface = level.getBlockState(hit.getBlockPos());
                if (surface.getFluidState().isEmpty() && (surface.ignitedByLava() || surface.is(Blocks.GRASS_BLOCK)))
                    ignite(level, arrow, hit);
                return true;
            }
            point = next;
            return ++ticks >= 16;
        }
    }

    public static void ignite(ServerLevel level, AbstractArrow arrow, BlockHitResult hit) {
        var pos = hit.getBlockPos().relative(hit.getDirection());
        if (!level.isLoaded(pos) || !level.getGameRules().get(GameRules.PROJECTILES_CAN_BREAK_BLOCKS)
            || !arrow.mayInteract(level, pos) || !level.isEmptyBlock(pos) || level.isRainingAt(pos)) return;
        var fire = BaseFireBlock.getState(level, pos);
        if (fire.canSurvive(level, pos)) level.setBlockAndUpdate(pos, fire);
    }
}
