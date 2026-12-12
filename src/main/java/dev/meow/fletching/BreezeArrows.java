package dev.meow.fletching;

import java.util.Optional;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SimpleExplosionDamageCalculator;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.BreezeWindCharge;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class BreezeArrows {
    private static final double RADIUS = 2.0;
    private static final float IMPACT_KNOCKBACK = 2.5f;
    private static final double CROSSWIND_STRENGTH = 3.10;
    private static final SimpleExplosionDamageCalculator BURST = new SimpleExplosionDamageCalculator(
        true, false, Optional.of(IMPACT_KNOCKBACK), BuiltInRegistries.BLOCK.get(BlockTags.BLOCKS_WIND_CHARGE_EXPLOSIONS).map(tag -> tag));

    public static void burst(ServerLevel level, AbstractArrow arrow, HitResult hit, Vec3 incoming) {
        Vec3 position = hit.getLocation();
        if (hit instanceof BlockHitResult block)
            position = position.add(Vec3.atLowerCornerOf(block.getDirection().getUnitVec3i()).scale(0.25));
        // Use the vanilla charge as the explosion source so its block interactions and game rules apply.
        var charge = new SideBurst(level, ProjectileUtil.computeMargin(arrow), incoming.normalize(), hit instanceof EntityHitResult entityHit ? entityHit.getEntity() : null);
        charge.setOwner(arrow.getOwner());
        charge.setPos(position);
        level.explode(charge, null, BURST, position.x, position.y, position.z, 3.0f, false,
            Level.ExplosionInteraction.TRIGGER, ParticleTypes.GUST_EMITTER_SMALL, ParticleTypes.GUST_EMITTER_LARGE,
            WeightedList.of(), SoundEvents.BREEZE_WIND_CHARGE_BURST);
    }

    /** An explosion source used only by Breeze shafts. Vanilla wind charges keep their radial impulse. */
    public static final class SideBurst extends BreezeWindCharge {
        private final float margin;
        private final Vec3 flight;
        private final Entity directHit;

        private SideBurst(ServerLevel level, float margin, Vec3 flight, Entity directHit) {
            super(EntityTypes.BREEZE_WIND_CHARGE, level);
            this.margin = margin;
            this.flight = flight;
            this.directHit = directHit;
        }

        public Vec3 sidewaysImpulse(Entity target, Vec3 impulse) {
            if (!(target instanceof LivingEntity)) return impulse;
            if (target == directHit || flight.lengthSqr() == 0 || impulse.lengthSqr() == 0) return Vec3.ZERO;
            var offset = target.getBoundingBox().getCenter().subtract(position());
            var side = sideDirection(flight, offset, target.getBoundingBox(), margin);
            if (Math.abs(offset.dot(flight)) > offset.dot(side)) return Vec3.ZERO;
            return side.scale(impulse.length());
        }
    }

    private static Vec3 sideDirection(Vec3 flight, Vec3 offset, AABB box, float margin) {
        var side = flight.horizontalDistanceSqr() < 1.0e-8
            ? new Vec3(offset.x, 0, offset.z).normalize()
            : new Vec3(-flight.z, 0, flight.x).normalize();
        double signed = offset.dot(side);
        double halfWidth = (Math.abs(side.x) * box.getXsize() + Math.abs(side.z) * box.getZsize()) * 0.5;
        // Leave the entire hittable width of the mob clear, including a glancing shot.
        if (Math.abs(signed) <= halfWidth + margin) return Vec3.ZERO;
        return signed < 0 ? side.scale(-1) : side;
    }

    public static void crosswind(ServerLevel level, AbstractArrow arrow, Vec3 from, Vec3 to, IntOpenHashSet pushed) {
        var segment = to.subtract(from);
        double lengthSqr = segment.lengthSqr();
        if (lengthSqr < 1.0e-6) return;
        var flight = segment.normalize();
        var owner = arrow.getOwner();
        var bounds = new AABB(from, to).inflate(RADIUS);
        for (var target : level.getEntitiesOfClass(LivingEntity.class, bounds, mob -> mob.isAlive() && !mob.isSpectator() && mob != owner)) {
            if (pushed.contains(target.getId())) continue;
            if (target instanceof Player player && (player.getAbilities().flying
                || owner instanceof Player shooter && !shooter.canHarmPlayer(player))) continue;
            var box = target.getBoundingBox();
            var center = box.getCenter();
            var offset = center.subtract(from);
            double along = offset.dot(flight);
            double halfLength = (Math.abs(flight.x) * box.getXsize() + Math.abs(flight.y) * box.getYsize()
                + Math.abs(flight.z) * box.getZsize()) * 0.5;
            if (along + halfLength < 0 || along - halfLength > segment.length()) continue;
            var direction = sideDirection(flight, offset, box, ProjectileUtil.computeMargin(arrow));
            if (direction.lengthSqr() == 0) continue;
            double fraction = Math.clamp(offset.dot(segment) / lengthSqr, 0.0, 1.0);
            var nearest = from.add(segment.scale(fraction));
            // A shaft passing the feet or head is still alongside a tall mob.
            var alongside = new Vec3(center.x, Math.clamp(nearest.y, box.minY, box.maxY), center.z);
            double distance = alongside.distanceTo(nearest);
            if (distance >= RADIUS) continue;
            if (level.clip(new ClipContext(nearest, alongside, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, arrow))
                .getType() != HitResult.Type.MISS) continue;
            double fractionOfRadius = distance / RADIUS;
            double strength = CROSSWIND_STRENGTH * (1 - fractionOfRadius * fractionOfRadius)
                * (1 - Math.clamp(target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, 1));
            if (strength <= 0) continue;
            pushed.add(target.getId());
            target.push(direction.scale(strength));
            target.syncVelocity = true;
        }
    }
}
