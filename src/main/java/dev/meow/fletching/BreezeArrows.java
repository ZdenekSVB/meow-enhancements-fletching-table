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
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.BreezeWindCharge;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class BreezeArrows {
    private static final double RADIUS = 2.0;
    private static final float IMPACT_KNOCKBACK = 1.25f;
    private static final double CROSSWIND_STRENGTH = 1.55;
    private static final SimpleExplosionDamageCalculator BURST = new SimpleExplosionDamageCalculator(
        true, false, Optional.of(IMPACT_KNOCKBACK), BuiltInRegistries.BLOCK.get(BlockTags.BLOCKS_WIND_CHARGE_EXPLOSIONS).map(tag -> tag));

    public static void burst(ServerLevel level, AbstractArrow arrow, HitResult hit) {
        Vec3 position = hit.getLocation();
        if (hit instanceof BlockHitResult block)
            position = position.add(Vec3.atLowerCornerOf(block.getDirection().getUnitVec3i()).scale(0.25));
        // Use the vanilla charge as the explosion source so its block interactions and game rules apply.
        var charge = new BreezeWindCharge(EntityTypes.BREEZE_WIND_CHARGE, level);
        charge.setOwner(arrow.getOwner());
        charge.setPos(position);
        level.explode(charge, null, BURST, position.x, position.y, position.z, 3.0f, false,
            Level.ExplosionInteraction.TRIGGER, ParticleTypes.GUST_EMITTER_SMALL, ParticleTypes.GUST_EMITTER_LARGE,
            WeightedList.of(), SoundEvents.BREEZE_WIND_CHARGE_BURST);
    }

    public static void crosswind(ServerLevel level, AbstractArrow arrow, Vec3 from, Vec3 to, IntOpenHashSet pushed) {
        var segment = to.subtract(from);
        double lengthSqr = segment.lengthSqr();
        if (lengthSqr < 1.0e-6) return;
        var owner = arrow.getOwner();
        var bounds = new AABB(from, to).inflate(RADIUS);
        for (var target : level.getEntitiesOfClass(LivingEntity.class, bounds, mob -> mob.isAlive() && !mob.isSpectator() && mob != owner)) {
            if (pushed.contains(target.getId())) continue;
            if (target instanceof Player player && (player.getAbilities().flying
                || owner instanceof Player shooter && !shooter.canHarmPlayer(player))) continue;
            var center = target.getBoundingBox().getCenter();
            double fraction = Mth.clamp(center.subtract(from).dot(segment) / lengthSqr, 0.0, 1.0);
            var nearest = from.add(segment.scale(fraction));
            var outward = center.subtract(nearest);
            double distance = outward.length();
            if (distance >= RADIUS) continue;
            if (level.clip(new ClipContext(nearest, center, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, arrow))
                .getType() != HitResult.Type.MISS) continue;
            double fractionOfRadius = distance / RADIUS;
            double strength = CROSSWIND_STRENGTH * (1 - fractionOfRadius * fractionOfRadius)
                * (1 - Mth.clamp(target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, 1));
            if (strength <= 0) continue;
            pushed.add(target.getId());
            var direction = distance < 1.0e-4 ? segment.normalize() : outward.scale(1.0 / distance);
            target.push(direction.scale(strength));
            target.syncVelocity = true;
        }
    }
}
