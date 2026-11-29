package dev.meow.fletching.mixin;

import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractSkeleton.class)
public interface SkeletonArrowAccessor {
    @Invoker("getArrow")
    AbstractArrow meow$makeArrow(ItemStack ammo, float power, ItemStack bow);
}
