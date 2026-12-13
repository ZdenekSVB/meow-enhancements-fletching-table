package dev.meow.fletching.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.meow.fletching.MobArrows;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Monster.class)
abstract class MobAmmoMixin {
    @ModifyReturnValue(method = "getProjectile", at = @At("RETURN"))
    private ItemStack meow$chooseAmmo(ItemStack vanilla) {
        var mob = (Monster) (Object) this;
        if (!vanilla.is(Items.ARROW) || mob.level().isClientSide() || vanilla == mob.getOffhandItem() || vanilla == mob.getMainHandItem())
            return vanilla;
        if (mob.getType() == EntityTypes.SKELETON) return MobArrows.choose(mob.getRandom(), false);
        if (mob.typeHolder().is(MobArrows.RAIDER_ARCHERS)) return MobArrows.choose(mob.getRandom(), true);
        return vanilla;
    }
}
