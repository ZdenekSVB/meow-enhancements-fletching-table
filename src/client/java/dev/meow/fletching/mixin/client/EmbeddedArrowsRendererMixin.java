package dev.meow.fletching.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.meow.fletching.ArrowParts;
import dev.meow.fletching.EmbeddedArrows;
import dev.meow.fletching.client.ArrowVisuals;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.projectile.ArrowModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
abstract class EmbeddedArrowsRendererMixin {
    @Unique private static final RenderStateDataKey<List<EmbeddedArrows.Mark>> MEOW_MARKS = RenderStateDataKey.create();
    @Unique private EntityRendererProvider.Context meow$context;
    @Unique private ArrowModel meow$model;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void meow$rememberContext(EntityRendererProvider.Context context, CallbackInfo ci) {
        meow$context = context;
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void meow$extractMarks(Entity entity, EntityRenderState state, float delta, CallbackInfo ci) {
        state.setData(MEOW_MARKS, entity instanceof Mob mob ? mob.getAttached(EmbeddedArrows.MARKS) : null);
    }

    @Inject(method = "submit", at = @At("HEAD"))
    private void meow$submitMarks(EntityRenderState state, PoseStack poses, SubmitNodeCollector collector,
                                  CameraRenderState camera, CallbackInfo ci) {
        var marks = state.getData(MEOW_MARKS);
        if (marks == null || marks.isEmpty() || state.isInvisible) return;
        if (meow$model == null) meow$model = new ArrowModel(meow$context.bakeLayer(ModelLayers.ARROW));
        poses.pushPose();
        if (state instanceof LivingEntityRenderState living) poses.rotateDegrees(Axis.YP, -living.bodyRot);
        var arrow = new ArrowRenderState();
        for (var mark : marks) {
            var parts = ArrowParts.fromVisualId(mark.variant());
            if (parts == null) continue;
            poses.pushPose();
            poses.translate(mark.x() * state.boundingBoxWidth, mark.y() * state.boundingBoxHeight,
                mark.z() * state.boundingBoxWidth);
            poses.rotateDegrees(Axis.YP, mark.yaw() - 90);
            poses.rotateDegrees(Axis.ZP, mark.pitch());
            collector.submitModel(meow$model, arrow, poses, ArrowVisuals.projectile(parts), state.lightCoords,
                OverlayTexture.NO_OVERLAY, state.outlineColor);
            poses.popPose();
        }
        poses.popPose();
    }
}
