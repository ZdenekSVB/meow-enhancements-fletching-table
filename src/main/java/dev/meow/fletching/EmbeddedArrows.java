package dev.meow.fletching;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

public final class EmbeddedArrows {
    private static final AttachmentType<List<ItemStack>> LOOT = AttachmentRegistry.create(
        Identifier.fromNamespaceAndPath(MeowFletching.ID, "embedded_arrow_loot"),
        builder -> builder.persistent(ItemStack.CODEC.listOf()));
    public static final AttachmentType<List<Mark>> MARKS = AttachmentRegistry.create(
        Identifier.fromNamespaceAndPath(MeowFletching.ID, "embedded_arrow_marks"),
        builder -> builder.persistent(Mark.CODEC.listOf())
            .syncWith(ByteBufCodecs.fromCodecTrusted(Mark.CODEC.listOf()), AttachmentSyncPredicate.all()));

    private EmbeddedArrows() {}

    public record Mark(byte variant, float x, float y, float z, float yaw, float pitch) {
        static final Codec<Mark> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.BYTE.fieldOf("variant").forGetter(Mark::variant),
            Codec.FLOAT.fieldOf("x").forGetter(Mark::x), Codec.FLOAT.fieldOf("y").forGetter(Mark::y),
            Codec.FLOAT.fieldOf("z").forGetter(Mark::z), Codec.FLOAT.fieldOf("yaw").forGetter(Mark::yaw),
            Codec.FLOAT.fieldOf("pitch").forGetter(Mark::pitch)).apply(i, Mark::new));

        static Mark at(AbstractArrow arrow, Mob mob, Vec3 point) {
            var offset = point.subtract(mob.position()).yRot(mob.yBodyRot * Mth.DEG_TO_RAD);
            var direction = arrow.getDeltaMovement();
            float yaw = (float)Math.toDegrees(Math.atan2(direction.x, direction.z));
            float pitch = (float)Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance()));
            return new Mark(ArrowParts.visualId(arrow.getPickupItemStackOrigin()),
                (float)Math.clamp(offset.x / mob.getBbWidth(), -0.5, 0.5),
                (float)Math.clamp(offset.y / mob.getBbHeight(), 0.05, 0.95),
                (float)Math.clamp(offset.z / mob.getBbWidth(), -0.5, 0.5), yaw + mob.yBodyRot, pitch);
        }
    }

    public static void initialize() {
        ServerLivingEntityEvents.AFTER_DEATH.register((target, source) -> {
            if (!(target instanceof Mob mob) || !(mob.level() instanceof ServerLevel level)) return;
            var loot = mob.removeAttached(LOOT);
            mob.removeAttached(MARKS);
            if (loot != null) for (var stack : loot) mob.spawnAtLocation(level, stack);
        });
    }

    public static int featherChance(ItemStack arrow) {
        var settings = FletchingConfig.gameplay();
        return arrow.has(MeowFletching.BOOSTED_FLIGHT) ? settings.windFeatherSalvage : settings.featherSalvage;
    }

    static List<ItemStack> salvage(ArrowParts parts, ItemStack ammo, RandomSource random) {
        var fragments = new ArrayList<ItemStack>(2);
        if (parts.tipped && random.nextInt(100) < parts.material.salvageChance)
            fragments.add(new ItemStack(parts.tip));
        if (parts.feathered && random.nextInt(100) < featherChance(ammo))
            fragments.add(new ItemStack(FletchingBatch.vane(ammo)));
        return fragments;
    }

    public static void hit(ServerLevel level, Mob mob, AbstractArrow arrow, Vec3 point, ArrowParts parts) {
        if (arrow.pickup != AbstractArrow.Pickup.ALLOWED) return;
        var weapon = arrow.getWeaponItem();
        if (weapon != null && EnchantmentHelper.getItemEnchantmentLevel(
            level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.INFINITY), weapon) > 0) return;

        var ammo = arrow.getPickupItemStackOrigin();
        boolean intact = parts.survivesImpact(arrow, level, point);
        var recovered = intact ? List.of(ammo.copyWithCount(1)) : salvage(parts, ammo, arrow.getRandom());
        if (recovered.isEmpty()) return;
        // A killing blow completes the death callback inside vanilla's damage call, before we arrive here.
        if (mob.isDeadOrDying()) {
            for (var stack : recovered) mob.spawnAtLocation(level, stack);
            return;
        }
        var loot = new ArrayList<>(mob.getAttachedOrElse(LOOT, List.of()));
        for (var stack : recovered) {
            int i = 0;
            while (i < loot.size() && !(ItemStack.isSameItemSameComponents(loot.get(i), stack)
                && loot.get(i).getCount() < loot.get(i).getMaxStackSize())) i++;
            if (i == loot.size()) loot.add(stack);
            else loot.set(i, stack.copyWithCount(loot.get(i).getCount() + 1));
        }
        mob.setAttached(LOOT, List.copyOf(loot));
        if (intact) {
            var marks = new ArrayList<>(mob.getAttachedOrElse(MARKS, List.of()));
            marks.add(Mark.at(arrow, mob, point));
            mob.setAttached(MARKS, List.copyOf(marks));
        }
    }
}
