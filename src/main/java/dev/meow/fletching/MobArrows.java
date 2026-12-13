package dev.meow.fletching;

import dev.meow.fletching.mixin.SkeletonArrowAccessor;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

public final class MobArrows {
    /** Pillagers and other illager archers (also Friends and Foes' illusioner) shoot the raiders' arrow mix. */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> RAIDER_ARCHERS = net.minecraft.tags.TagKey.create(
        net.minecraft.core.registries.Registries.ENTITY_TYPE, net.minecraft.resources.Identifier.fromNamespaceAndPath(MeowFletching.ID, "raider_archers"));
    private static final AttachmentType<ItemStackTemplate> LAST_SHOT = AttachmentRegistry.create(
        Identifier.fromNamespaceAndPath(MeowFletching.ID, "last_mob_arrow"),
        builder -> builder.persistent(ItemStackTemplate.CODEC));

    private MobArrows() {}
    static void initialize() {}

    public static void rememberShot(Mob mob, AbstractArrow projectile) {
        var ammo = projectile.getPickupItemStackOrigin();
        if (Quiver.isArrow(ammo)) mob.setAttached(LAST_SHOT, ItemStackTemplate.fromNonEmptyStack(ammo, 1));
    }

    public static Consumer<ItemStack> matchArrowDrops(Mob mob, Consumer<ItemStack> drop) {
        return new Consumer<>() {
            private ItemStack ammo;
            @Override public void accept(ItemStack rolled) {
                if (!Quiver.isArrow(rolled)) {
                    drop.accept(rolled);
                    return;
                }
                // Resolve once, after vanilla has rolled the quantity and Looting bonus.
                if (ammo == null) ammo = currentAmmo(mob);
                if (ammo.isEmpty()) {
                    drop.accept(rolled);
                    return;
                }
                for (int left = rolled.getCount(); left > 0; left -= ammo.getMaxStackSize())
                    drop.accept(ammo.copyWithCount(Math.min(left, ammo.getMaxStackSize())));
            }
        };
    }

    private static ItemStack currentAmmo(Mob mob) {
        for (var hand : InteractionHand.values()) {
            var charged = mob.getItemInHand(hand).get(DataComponents.CHARGED_PROJECTILES);
            if (charged != null) {
                var loaded = charged.itemCopies().filter(Quiver::isArrow).findFirst();
                if (loaded.isPresent()) return lootCopy(loaded.get());
            }
        }
        var previous = mob.getAttached(LAST_SHOT);
        if (previous != null) return lootCopy(previous.create());

        if (mob instanceof AbstractSkeleton skeleton) {
            var bow = mob.getItemInHand(ProjectileUtil.getWeaponHoldingHand(mob, Items.BOW));
            if (!bow.is(Items.BOW)) bow = Items.BOW.getDefaultInstance();
            var ammo = mob.getProjectile(bow);
            if (ammo.isEmpty()) return ItemStack.EMPTY;
            // Strays, bogged and parched coat the projectile inside their own getArrow override.
            var preview = ((SkeletonArrowAccessor) skeleton).meow$makeArrow(ammo.copy(), 1.0F, bow);
            return lootCopy(preview.getPickupItemStackOrigin());
        }
        for (var hand : InteractionHand.values()) {
            var weapon = mob.getItemInHand(hand);
            if (weapon.getItem() instanceof ProjectileWeaponItem) {
                var ammo = mob.getProjectile(weapon);
                if (Quiver.isArrow(ammo)) return lootCopy(ammo);
            }
        }
        if (mob.typeHolder().is(RAIDER_ARCHERS)) return choose(mob.getRandom(), true);
        return ItemStack.EMPTY;
    }

    private static ItemStack lootCopy(ItemStack ammo) {
        var copy = ammo.is(Items.ARROW) && ammo.has(DataComponents.POTION_CONTENTS)
            ? ammo.transmuteCopy(Items.TIPPED_ARROW, 1) : ammo.copyWithCount(1);
        copy.remove(DataComponents.INTANGIBLE_PROJECTILE);
        return copy;
    }

    public static ItemStack choose(RandomSource random, boolean pillager) {
        int roll = random.nextInt(100);
        ArrowParts.Body body;
        HeadShape head = HeadShape.BASIC;
        if (pillager) {
            body = roll < 70 ? ArrowParts.Body.WOOD : roll < 90 ? ArrowParts.Body.BONE : ArrowParts.Body.BAMBOO;
            head = switch (random.nextInt(4)) {
                case 0 -> HeadShape.PIERCING;
                case 1 -> HeadShape.BARBED;
                default -> HeadShape.BASIC;
            };
        } else {
            body = roll < 60 ? ArrowParts.Body.BONE : roll < 85 ? ArrowParts.Body.WOOD
                : roll < 95 ? ArrowParts.Body.BAMBOO : ArrowParts.Body.COPPER;
        }
        var stack = new ItemStack(ArrowParts.of(body, head.point(), true).item);
        if (random.nextInt(5) == 0) stack.set(MeowFletching.INLAYS, new ArrowInlays(false, List.of(ArrowInlays.Kind.AMETHYST)));
        return stack;
    }
}
