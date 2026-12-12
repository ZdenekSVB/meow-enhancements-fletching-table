package dev.meow.fletching.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.meow.fletching.EmbeddedArrows;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The point and direction of a surviving arrow in the struck model part's coordinates. */
public record EmbeddedArrowAnchor(List<ModelPart> chain, Vec3 point, float yaw, float pitch) {
    public void apply(PoseStack poses) {
        for (var part : chain) part.translateAndRotate(poses);
        poses.translate(point.x, point.y, point.z);
        poses.rotateDegrees(Axis.YP, yaw - 90);
        poses.rotateDegrees(Axis.ZP, pitch);
    }

    public static EmbeddedArrowAnchor locate(ModelPart root, EmbeddedArrows.Mark mark, LivingEntityRenderState state) {
        float width = state.boundingBoxWidth / state.scale;
        float height = state.boundingBoxHeight / state.scale;
        // LivingEntityRenderer's model space has its origin 1.501 above the feet, with Y and Z reversed.
        var point = new Vector3f(mark.x() * width, 1.501f - mark.y() * height, -mark.z() * width);
        double yaw = Math.toRadians(mark.yaw()), pitch = Math.toRadians(mark.pitch());
        var flight = new Vector3f((float)(Math.sin(yaw) * Math.cos(pitch)), (float)-Math.sin(pitch),
            (float)(-Math.cos(yaw) * Math.cos(pitch)));
        float reach = Math.max(1, Math.max(width, height));
        class Surface implements ModelPart.Visitor {
            EmbeddedArrowAnchor best;
            boolean intersects;
            float distance = Float.POSITIVE_INFINITY;

            @Override public void visit(PoseStack.Pose pose, String path, int index, ModelPart.Cube cube) {
                if (cube.maxX <= cube.minX || cube.maxY <= cube.minY || cube.maxZ <= cube.minZ) return;
                var chain = new ArrayList<ModelPart>();
                var part = root;
                chain.add(root);
                for (var name : path.split("/")) {
                    if (name.isEmpty()) continue;
                    part = part.getChild(name);
                    if (!part.visible) return;
                    chain.add(part);
                }
                if (part.skipDraw || Math.abs(pose.pose().determinant()) < 1e-8f) return;
                var inverse = new Matrix4f(pose.pose()).invert();
                var local = new Vec3(inverse.transformPosition(new Vector3f(point)));
                var direction = new Vec3(inverse.transformDirection(new Vector3f(flight)));
                var box = new AABB(cube.minX / 16f, cube.minY / 16f, cube.minZ / 16f,
                    cube.maxX / 16f, cube.maxY / 16f, cube.maxZ / 16f);
                var entry = box.clip(local.subtract(direction.scale(reach)), local.add(direction.scale(reach)));
                boolean crosses = box.contains(local) || entry.isPresent();
                if (intersects && !crosses) return;
                // Vanilla's projectile margin can register a grazing hit just outside the visible model.
                var contact = box.contains(local) ? local : entry.orElseGet(() -> new Vec3(
                    Math.clamp(local.x, box.minX, box.maxX), Math.clamp(local.y, box.minY, box.maxY),
                    Math.clamp(local.z, box.minZ, box.maxZ)));
                float offset = pose.pose().transformPosition(contact.toVector3f()).distanceSquared(point);
                if (crosses == intersects && offset >= distance) return;
                intersects = crosses;
                distance = offset;
                best = new EmbeddedArrowAnchor(chain, contact.lerp(box.getCenter(), 0.12),
                    (float)Math.toDegrees(Math.atan2(direction.x, direction.z)),
                    (float)Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance())));
            }
        }
        var surface = new Surface();
        root.visit(new PoseStack(), surface);
        return surface.best;
    }
}
