package dev.meow.fletching.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import dev.meow.fletching.client.ArrowVisuals;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ItemModelResolver.class)
abstract class NockedItemRendererMixin {
    @ModifyArg(method = "appendItemLayers", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/item/ItemModelResolver;getItemModel(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/item/ItemModel;"), index = 0)
    private Identifier meow$nockedModel(Identifier original, @Local(argsOnly = true) ItemStack stack,
                                        @Local(argsOnly = true) ItemOwner owner) {
        Identifier nocked = ArrowVisuals.nockedModel(stack, owner instanceof LivingEntity living ? living : null);
        return nocked != null ? nocked : original;
    }
}
