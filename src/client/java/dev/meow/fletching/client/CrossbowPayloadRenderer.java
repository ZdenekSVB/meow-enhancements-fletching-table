package dev.meow.fletching.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.meow.fletching.CrossbowPayload;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ThrownItemRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;

public final class CrossbowPayloadRenderer extends EntityRenderer<CrossbowPayload, CrossbowPayloadRenderer.State> {
    public static final class State extends ThrownItemRenderState {
        boolean tool;
        float yaw;
        float pitch;
    }

    private final ItemModelResolver models;

    public CrossbowPayloadRenderer(EntityRendererProvider.Context context) {
        super(context);
        models = context.getItemModelResolver();
    }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(CrossbowPayload shot, State state, float partialTick) {
        super.extractRenderState(shot, state, partialTick);
        var stack = shot.getItem();
        state.tool = CrossbowPayload.isTool(stack);
        var velocity = shot.getDeltaMovement();
        state.yaw = (float) Math.toDegrees(Math.atan2(velocity.x, velocity.z));
        state.pitch = (float) Math.toDegrees(Math.atan2(velocity.y, velocity.horizontalDistance()));
        models.updateForNonLiving(state.item, stack, state.tool ? ItemDisplayContext.FIXED : ItemDisplayContext.GROUND, shot);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        if (state.tool) {
            pose.rotate(Axis.YP.rotationDegrees(state.yaw));
            pose.rotate(Axis.XP.rotationDegrees(-state.pitch));
            // Cant the spin plane so the head and handle can be seen from behind the shot.
            pose.rotate(Axis.YP.rotationDegrees(55));
            pose.rotate(Axis.ZP.rotationDegrees(-32 * state.ageInTicks));
        } else {
            pose.rotate(camera.orientation);
        }
        state.item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }
}
