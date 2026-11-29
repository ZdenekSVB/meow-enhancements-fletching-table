package dev.meow.fletching.mixin;

import dev.meow.fletching.MobArrows;
import java.util.function.Consumer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
abstract class MobArrowLootMixin {
    @ModifyVariable(method = "dropFromLootTable(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;ZLnet/minecraft/resources/ResourceKey;Ljava/util/function/Consumer;)V",
        at = @At("HEAD"), argsOnly = true)
    private Consumer<ItemStack> meow$matchAmmunition(Consumer<ItemStack> drops) {
        return (Object) this instanceof Mob mob ? MobArrows.matchArrowDrops(mob, drops) : drops;
    }
}
