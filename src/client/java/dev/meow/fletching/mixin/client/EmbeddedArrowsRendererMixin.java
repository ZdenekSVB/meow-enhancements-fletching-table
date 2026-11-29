package dev.meow.fletching.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.meow.fletching.client.EmbeddedArrowAnchor;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.EntityModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Shadow;
import dev.meow.fletching.ArrowParts;
import dev.meow.fletching.EmbeddedArrows;
import dev.meow.fletching.client.ArrowVisuals;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.projectile.ArrowModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class EmbeddedArrowsRendererMixin<S extends LivingEntityRenderState, M extends EntityModel<? super S>> {
    @Shadow public abstract M getModel();
    @Unique private Map<M, Map<EmbeddedArrows.Mark, EmbeddedArrowAnchor>> meow$anchors;
    @Unique private static final RenderStateDataKey<List<EmbeddedArrows.Mark>> MEOW_MARKS = RenderStateDataKey.create();
    @Unique private EntityRendererProvider.Context meow$context;
    @Unique private ArrowModel meow$model;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void meow$rememberContext(EntityRendererProvider.Context context, M model, float shadow, CallbackInfo ci) {
        meow$context = context;
        meow$anchors = new WeakHashMap<>();
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void meow$extractMarks(LivingEntity entity, S state, float delta, CallbackInfo ci) {
        state.setData(MEOW_MARKS, entity instanceof Mob mob ? mob.getAttached(EmbeddedArrows.MARKS) : null);
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"))
    private void meow$submitMarks(S state, PoseStack poses, SubmitNodeCollector collector,
                                  CameraRenderState camera, CallbackInfo ci) {
        var marks = state.getData(MEOW_MARKS);
        if (marks == null || marks.isEmpty() || state.isInvisible) return;
        if (meow$model == null) meow$model = new ArrowModel(meow$context.bakeLayer(ModelLayers.ARROW));
        var model = getModel();
        model.setupAnim(state);
        var anchors = meow$anchors.computeIfAbsent(model, ignored -> new WeakHashMap<>());
        var arrow = new ArrowRenderState();
        for (var mark : marks) {
            var parts = ArrowParts.fromVisualId(mark.variant());
            if (parts == null) continue;
            var anchor = anchors.computeIfAbsent(mark, hit -> EmbeddedArrowAnchor.locate(model.root(), hit, state));
            if (anchor == null) continue;
            poses.pushPose();
            anchor.apply(poses);
            collector.submitModel(meow$model, arrow, poses, ArrowVisuals.projectile(parts), state.lightCoords,
                OverlayTexture.NO_OVERLAY, state.outlineColor);
            poses.popPose();
        }
    }
}
