package dev.greatblades.ability;

import dev.greatblades.fx.Vfx;
import dev.greatblades.util.Carver;
import dev.greatblades.util.Fx;
import dev.greatblades.util.Scheduler;
import dev.greatblades.util.Targets;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;

/**
 * A crescent slash that shows up in the air and flies forward, hitting everything it passes
 * and cutting a gash through the blocks in its way.
 */
public final class Slash {

    /** Slash shape on the texture: arc radius and how far the arc's tip is in front of the sprite center (times width). */
    static final double ARC_RADIUS = 0.53;
    static final double ARC_TIP = 0.47;
    static final double HALF_ANGLE = Math.toRadians(70);

    // settings
    double width = 6;
    double speed = 1.0;
    int life = 18;
    float damage = 8;
    /** Block rows cut above/below the slash plane center (0 = a thin cut). */
    int thickness = 1;
    double knockback = 0.6;
    float startScale = 0.3f;
    boolean cutBlocks = true;
    int color = 0xFFFFFF;
    int accent = 0xFFFFFF;

    private Slash() {
    }

    /** forward, right, up of a slash aimed with {@code yaw}/{@code pitch} (degrees) and tilted by {@code roll} (radians). */
    public static Vec3d[] basis(float yawDeg, float pitchDeg, double roll) {
        double yaw = Math.toRadians(yawDeg);
        double pitch = Math.toRadians(pitchDeg);
        Vec3d f = new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d up = right.crossProduct(f).normalize();
        Vec3d r2 = right.multiply(Math.cos(roll)).add(up.multiply(Math.sin(roll)));
        Vec3d u2 = up.multiply(Math.cos(roll)).subtract(right.multiply(Math.sin(roll)));
        return new Vec3d[]{f, r2, u2};
    }

    /** Rotation that lays the flat slash sprite into the plane of {@link #basis}. */
    public static Quaternionf rotation(float yawDeg, float pitchDeg, double roll) {
        return new Quaternionf()
                .rotationY((float) (Math.PI - Math.toRadians(yawDeg)))
                .rotateX((float) -Math.toRadians(pitchDeg))
                .rotateZ((float) roll);
    }

    /** A slash sprite that appears, flashes and fades on the spot (no movement, no damage). */
    public static DisplayEntity.ItemDisplayEntity flash(Ctx c, Vfx.Sprite sprite, Vec3d at, float yaw, float pitch, double roll,
                                                       float width, int color, int grow, int hold, int fade) {
        DisplayEntity.ItemDisplayEntity d = Vfx.sprite(c.w(), at, sprite, color, DisplayEntity.BillboardMode.FIXED, 0.01f, grow + hold + fade + 3);
        if (d == null) return null;
        Quaternionf rot = rotation(yaw, pitch, roll);
        Vfx.set(d, new Vector3f(), rot, new Vector3f(width * 0.35f, 1f, width * 0.35f), 0);
        Vfx.next(c.p(), () -> Vfx.set(d, new Vector3f(), rot, new Vector3f(width, 1f, width), grow));
        Scheduler.later(c.p(), 1 + grow + hold, () -> Vfx.set(d, new Vector3f(), rot, new Vector3f(width * 1.15f, 1f, width * 0.05f), fade));
        return d;
    }

    // ------------------------------------------------------------------ flying slashes

    public static Builder fly(Ctx c) {
        return new Builder(c);
    }

    public static final class Builder {
        private final Ctx c;
        private final Slash s = new Slash();
        private Vec3d origin;
        private float yaw, pitch;
        private double roll;

        Builder(Ctx c) {
            this.c = c;
            this.origin = c.eye().add(0, -0.35, 0).add(c.look().multiply(1.2));
            this.yaw = c.p().getYaw();
            // slashes fly level (through walls, over the ground) unless you clearly aim up or down
            float look = c.p().getPitch();
            this.pitch = Math.abs(look) < 28f ? 0f : look - Math.signum(look) * 28f;
            s.color = c.color();
            s.accent = c.accent();
        }

        public Builder width(double w) { s.width = w; return this; }
        public Builder speed(double v) { s.speed = v; return this; }
        public Builder life(int t) { s.life = t; return this; }
        public Builder damage(float d) { s.damage = d; return this; }
        public Builder thickness(int t) { s.thickness = t; return this; }
        public Builder knockback(double k) { s.knockback = k; return this; }
        public Builder roll(double r) { this.roll = r; return this; }
        public Builder pitch(float p) { this.pitch = p; return this; }
        public Builder origin(Vec3d o) { this.origin = o; return this; }
        public Builder noBlockCuts() { s.cutBlocks = false; return this; }

        public void launch() {
            s.start(c, origin, yaw, pitch, roll);
        }
    }

    private void start(Ctx c, Vec3d origin, float yaw, float pitch, double roll) {
        Vec3d[] b = basis(yaw, pitch, roll);
        Vec3d f = b[0], right = b[1], up = b[2];
        Quaternionf rot = rotation(yaw, pitch, roll);
        float w = (float) width;
        DisplayEntity.ItemDisplayEntity glow = Vfx.sprite(c.w(), origin, Vfx.Sprite.SLASH, color, DisplayEntity.BillboardMode.FIXED, 0.01f, life + 6);
        Vfx.set(glow, new Vector3f(), rot, new Vector3f(w * startScale, 1f, w * startScale), 0);
        Vfx.next(c.p(), () -> Vfx.set(glow, new Vector3f(), rot, new Vector3f(w, 1f, w), 3));

        Carver carver = new Carver(c);
        Set<Integer> hitIds = new HashSet<>();
        Vec3d[] pos = {origin};
        // level or upward slashes don't dig into the floor you stand on; aim down to carve the ground
        final int floorY = pitch > 0.5f ? Integer.MIN_VALUE : BlockPos.ofFloored(c.feet().add(0, 0.2, 0)).getY();
        int[] blockedTicks = {0};

        Scheduler.run(null, age -> {
            if (glow != null && glow.isRemoved()) return true;
            Vec3d center = pos[0];
            Vec3d tip = center.add(f.multiply(ARC_TIP * width));
            Vec3d arcCenter = tip.subtract(f.multiply(ARC_RADIUS * width));

            // ---- visuals: glowing arc of particles following the sprite
            if (age % 1 == 0) {
                Fx.arc(c.w(), Fx.dust(color, 1.6f), tip, b, ARC_RADIUS * width, HALF_ANGLE * 0.9, (int) (10 + width * 2), 0.06);
                Fx.arc(c.w(), Fx.dust(0xFFFFFF, 0.9f), tip.subtract(f.multiply(0.15)), b, ARC_RADIUS * width, HALF_ANGLE * 0.7, (int) (6 + width), 0.03);
                if (age % 2 == 0) Fx.arc(c.w(), ParticleTypes.SWEEP_ATTACK, tip, b, ARC_RADIUS * width * 0.9, HALF_ANGLE * 0.6, 3, 0.1);
                Fx.p(c.w(), ParticleTypes.CLOUD, center.subtract(f.multiply(0.6)), 2, width * 0.15, 0.1, width * 0.15, 0.01);
            }

            // ---- hit everything the crescent passes through
            double reachBack = speed + 0.8;
            Box box = new Box(center, center).expand(width * 0.6 + 1.5);
            for (LivingEntity e : Targets.inBox(c, box)) {
                if (hitIds.contains(e.getId())) continue;
                Vec3d rel = e.getBoundingBox().getCenter().subtract(center);
                double along = rel.dotProduct(f), side = rel.dotProduct(right), off = rel.dotProduct(up);
                double halfH = e.getHeight() * 0.5 + 0.6 + thickness * 0.5;
                if (Math.abs(off) > halfH || Math.abs(side) > width * 0.5 + e.getWidth() * 0.5) continue;
                if (along < -reachBack || along > ARC_TIP * width + 0.6) continue;
                hitIds.add(e.getId());
                Targets.hit(c, e, damage);
                Targets.push(e, f.multiply(knockback).add(0, 0.25, 0));
                Vec3d at = e.getBoundingBox().getCenter();
                Fx.p(c.w(), ParticleTypes.SWEEP_ATTACK, at, 2, 0.3, 0);
                Fx.p(c.w(), ParticleTypes.CRIT, at, 14, 0.4, 0.4);
                Fx.p(c.w(), Fx.dust(accent, 1.2f), at, 10, 0.4, 0.05);
            }

            // ---- cut a gash through the blocks along the crescent
            int samples = 0, walls = 0;
            if (cutBlocks) {
                double R = ARC_RADIUS * width;
                int steps = Math.max(6, (int) (2 * HALF_ANGLE * R / 0.45));
                Set<BlockPos> done = new HashSet<>();
                for (int i = 0; i <= steps; i++) {
                    double a = -HALF_ANGLE * 0.92 + 1.84 * HALF_ANGLE * i / steps;
                    Vec3d pt = tip.add(f.multiply(Math.cos(a) * R - R)).add(right.multiply(Math.sin(a) * R));
                    for (int t = -thickness; t <= thickness; t++) {
                        Vec3d q = pt.add(up.multiply(t * 0.55));
                        for (int k = 0; k <= (speed > 1.1 ? 1 : 0); k++) {
                            BlockPos bp = BlockPos.ofFloored(q.subtract(f.multiply(k * speed * 0.5)));
                            if (bp.getY() < floorY || !done.add(bp)) continue;
                            samples++;
                            if (carver.blocks(bp)) {
                                walls++;
                            } else {
                                carver.cut(bp, 0.035, f.multiply(0.25));
                            }
                        }
                    }
                }
            }

            boolean end = age >= life;
            if (samples > 0 && walls > samples * 0.45) {
                blockedTicks[0]++;
                if (blockedTicks[0] >= 2) end = true;
            }
            if (end) {
                Fx.p(c.w(), Fx.dust(color, 2.0f), tip, 30, width * 0.25, 0.3, width * 0.25, 0.05);
                Fx.p(c.w(), ParticleTypes.EXPLOSION, tip, 1, 0, 0);
                Fx.p(c.w(), ParticleTypes.CLOUD, tip, 10, width * 0.2, 0.1);
                Vfx.set(glow, new Vector3f(), rot, new Vector3f(w * 1.2f, 1f, w * 0.02f), 3);
                dev.greatblades.util.Scheduler.later(null, 4, () -> Vfx.kill(glow));
                return true;
            }

            // ---- move on
            pos[0] = center.add(f.multiply(speed));
            Vfx.moveTo(glow, pos[0]);
            return false;
        });
    }
}
