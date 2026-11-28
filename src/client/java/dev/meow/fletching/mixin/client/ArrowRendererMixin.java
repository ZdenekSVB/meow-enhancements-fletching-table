package dev.meow.fletching.mixin.client;

import dev.meow.fletching.ArrowAppearance;
import dev.meow.fletching.ArrowParts;
import dev.meow.fletching.client.ArrowVisuals;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.TippableArrowRenderer;
import net.minecraft.client.renderer.entity.state.TippableArrowRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TippableArrowRenderer.class)
abstract class ArrowRendererMixin {
    @Unique private static final RenderStateDataKey<ArrowParts> MEOW_PARTS = RenderStateDataKey.create();

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/projectile/arrow/Arrow;Lnet/minecraft/client/renderer/entity/state/TippableArrowRenderState;F)V", at = @At("TAIL"))
    private void meow$extract(Arrow arrow, TippableArrowRenderState state, float delta, CallbackInfo ci) {
        state.setData(MEOW_PARTS, ((ArrowAppearance) arrow).meow$visibleArrow());
    }

    @Inject(method = "getTextureLocation(Lnet/minecraft/client/renderer/entity/state/TippableArrowRenderState;)Lnet/minecraft/resources/Identifier;", at = @At("HEAD"), cancellable = true)
    private void meow$texture(TippableArrowRenderState state, CallbackInfoReturnable<Identifier> cir) {
        ArrowParts parts = state.getData(MEOW_PARTS);
        if (parts != null) cir.setReturnValue(ArrowVisuals.projectile(parts));
    }
}
