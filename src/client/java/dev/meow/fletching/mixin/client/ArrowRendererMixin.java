package dev.meow.fletching.mixin.client;

import dev.meow.fletching.ArrowAppearance;
import dev.meow.fletching.client.ArrowVisuals;
import net.minecraft.client.render.entity.ArrowEntityRenderer;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ArrowEntityRenderer.class)
abstract class ArrowRendererMixin {
    @Inject(method = "getTexture(Lnet/minecraft/entity/projectile/ArrowEntity;)Lnet/minecraft/util/Identifier;",
        at = @At("HEAD"), cancellable = true)
    private void meow$texture(ArrowEntity arrow, CallbackInfoReturnable<Identifier> cir) {
        var parts = ((ArrowAppearance) arrow).meow$visibleArrow();
        if (parts != null) cir.setReturnValue(ArrowVisuals.projectile(parts));
    }
}
