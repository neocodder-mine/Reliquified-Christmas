package org.mirror.reliauifiedchristmas;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;

final class FestiveCandyModel {
    static final int ANIMATION_TICKS = 30;
    private static final float PIXEL = 1F / 16F;
    static final List<Cuboid> CUBES = List.of(
            new Cuboid(-8, 0, -8, 8, 80, 8, 0, 0),
            new Cuboid(8, 64, -8, 40, 80, 8, 0, 96),
            new Cuboid(24, 48, -8, 40, 64, 8, 64, 0)
    );

    // Linear keyframes from the vlz animation in candy_big_textured.bbmodel.
    private static final Keyframe[] POSITION = {
            new Keyframe(0.0F, 0.0F, -80.0F, 0.0F),
            new Keyframe(0.04167F, 0.0F, -77.78F, 1.33F),
            new Keyframe(0.08333F, 2.0F, -75.56F, 1.17F),
            new Keyframe(0.125F, 0.0F, -73.33F, 1.0F),
            new Keyframe(0.16667F, 0.0F, -71.11F, -1.03F),
            new Keyframe(0.20833F, 0.0F, -68.89F, 7.0F),
            new Keyframe(0.25F, 0.0F, -66.67F, 1.03F),
            new Keyframe(0.29167F, 0.0F, -64.45F, -1.0F),
            new Keyframe(0.33333F, 0.0F, -62.23F, 0.03F),
            new Keyframe(0.375F, 0.0F, -60.01F, 2.03F),
            new Keyframe(0.41667F, 0.0F, -57.79F, -0.05F),
            new Keyframe(0.45833F, 0.0F, -55.57F, 0.95F),
            new Keyframe(0.5F, 2.0F, -53.35F, 0.91F),
            new Keyframe(0.54167F, -0.08F, -51.13F, 0.87F),
            new Keyframe(0.58333F, -0.08F, -48.91F, 2.83F),
            new Keyframe(0.625F, -0.08F, -46.69F, 4.7F),
            new Keyframe(0.66667F, -0.08F, -44.47F, 3.48F),
            new Keyframe(0.70833F, -2.08F, -42.25F, 3.31F),
            new Keyframe(0.75F, 0.03F, -40.03F, 3.14F),
            new Keyframe(0.79167F, -0.97F, -37.81F, 2.97F),
            new Keyframe(0.83333F, -0.91F, -35.58F, 1.29F),
            new Keyframe(0.875F, -0.86F, -33.36F, 1.62F),
            new Keyframe(0.91667F, 0.2F, -31.14F, 1.51F),
            new Keyframe(0.95833F, 0.19F, -28.92F, 2.4F),
            new Keyframe(1.0F, 0.18F, -26.7F, 1.22F),
            new Keyframe(1.04167F, 0.16F, -24.47F, -0.88F),
            new Keyframe(1.08333F, 0.15F, -22.25F, 0.2F),
            new Keyframe(1.125F, 0.13F, -20.02F, -0.82F),
            new Keyframe(1.16667F, -0.88F, -17.8F, -0.73F),
            new Keyframe(1.20833F, 0.23F, -15.58F, -0.64F),
            new Keyframe(1.25F, 0.2F, -13.35F, 1.45F),
            new Keyframe(1.29167F, 1.17F, -11.12F, 1.21F),
            new Keyframe(1.33333F, -1.06F, -8.9F, 1.97F),
            new Keyframe(1.375F, 0.21F, -6.67F, 0.48F),
            new Keyframe(1.41667F, 0.14F, -4.45F, -1.68F),
            new Keyframe(1.45833F, 1.07F, -2.23F, -0.84F),
            new Keyframe(1.5F, 0.0F, 0.0F, 0.0F)
    };
    private static final Keyframe[] ROTATION = {
            new Keyframe(0.0F, 0.0F, 0.0F, 0.0F),
            new Keyframe(0.08333F, -2.5F, 0.0F, 0.0F),
            new Keyframe(0.16667F, 2.5F, 0.0F, 0.0F),
            new Keyframe(0.25F, -2.5F, 0.0F, 0.0F),
            new Keyframe(0.33333F, -2.4976F, -0.109F, -2.4976F),
            new Keyframe(0.41667F, -2.4976F, 0.109F, 2.4976F),
            new Keyframe(0.5F, -4.9976F, 0.109F, 2.4976F),
            new Keyframe(0.58333F, 0.0024F, 0.109F, 2.4976F),
            new Keyframe(0.625F, -0.0072F, 0.1088F, -2.5024F),
            new Keyframe(0.66667F, -5.0072F, 0.1088F, -2.5024F),
            new Keyframe(0.70833F, -4.9977F, 0.3268F, -0.0119F),
            new Keyframe(0.75F, -2.5F, 0.0F, 0.0F),
            new Keyframe(0.79167F, 2.5F, 0.0F, 0.0F),
            new Keyframe(0.875F, -2.5F, 0.0F, 0.0F),
            new Keyframe(0.95833F, -2.4976F, -0.109F, -2.4976F),
            new Keyframe(1.04167F, -2.4976F, 0.109F, 2.4976F),
            new Keyframe(1.125F, -4.9976F, 0.109F, 2.4976F),
            new Keyframe(1.20833F, 0.0024F, 0.109F, 2.4976F),
            new Keyframe(1.29167F, -0.0072F, 0.1088F, -2.5024F),
            new Keyframe(1.375F, -5.0072F, 0.1088F, -2.5024F),
            new Keyframe(1.45833F, -4.9977F, 0.3268F, -0.0119F)
    };

    private FestiveCandyModel() {}

    static Matrix4f pose(float yaw, float animationTicks) {
        float seconds = animationTicks / 20F;
        Vector3f position = sample(POSITION, seconds);
        Vector3f rotation = sample(ROTATION, seconds);
        return new Matrix4f()
                .rotateY(-yaw * Mth.DEG_TO_RAD)
                .translate((position.x - 2) * PIXEL, (position.y + 7) * PIXEL, position.z * PIXEL)
                .rotateZYX(rotation.z * Mth.DEG_TO_RAD, rotation.y * Mth.DEG_TO_RAD, rotation.x * Mth.DEG_TO_RAD)
                .translate(2 * PIXEL, -7 * PIXEL, 0);
    }

    private static Vector3f sample(Keyframe[] track, float seconds) {
        for (int i = 1; i < track.length; i++) {
            Keyframe end = track[i];
            if (seconds <= end.time) {
                Keyframe start = track[i - 1];
                float progress = Mth.clamp((seconds - start.time) / (end.time - start.time), 0F, 1F);
                return new Vector3f(Mth.lerp(progress, start.x, end.x), Mth.lerp(progress, start.y, end.y),
                        Mth.lerp(progress, start.z, end.z));
            }
        }
        Keyframe end = track[track.length - 1];
        return new Vector3f(end.x, end.y, end.z);
    }

    record Cuboid(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, int u, int v) {
        AABB bounds(Matrix4f pose, Vec3 origin) {
            var min = new Vector3f();
            var max = new Vector3f();
            pose.transformAab(minX * PIXEL, minY * PIXEL, minZ * PIXEL, maxX * PIXEL, maxY * PIXEL, maxZ * PIXEL, min, max);
            return new AABB(min.x, min.y, min.z, max.x, max.y, max.z).move(origin);
        }
    }

    private record Keyframe(float time, float x, float y, float z) {}
}
