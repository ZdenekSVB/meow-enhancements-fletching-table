package dev.meow.fletching.mixin;

import dev.meow.fletching.Quiver;
import dev.meow.fletching.QuiverAmmo;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemStack.class)
abstract class QuiverAmmoMixin implements QuiverAmmo {
    @Unique private Quiver.Supply meow$supply;
    public void meow$setSupply(Quiver.Supply source) { meow$supply = source; }
    public Quiver.Supply meow$getSupply() { return meow$supply; }
}
