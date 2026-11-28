package dev.meow.fletching.mixin;

import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.AbstractWindCharge;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractWindCharge.class)
public interface WindChargeAccess {
    @Invoker("explode")
    void meow$burst(Vec3 position);
}
