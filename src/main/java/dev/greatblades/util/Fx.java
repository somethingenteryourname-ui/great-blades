package dev.greatblades.util;

import dev.greatblades.Config;
import dev.greatblades.net.Net;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.DustColorTransitionParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** Particle + sound building blocks for the blade moves (spawned on the server, seen by every player nearby). */
public final class Fx {

    private static final Random RANDOM = Random.create();
    private static final double EYE_CLEAR = 2.0;

    private Fx() {
    }

    public static double rand(double min, double max) {
        return min + RANDOM.nextDouble() * (max - min);
    }

    public static Random random() {
        return RANDOM;
    }

    // ---------------------------------------------------------------- particle types

    public static DustParticleEffect dust(int rgb, float size) {
        return new DustParticleEffect(rgb, MathHelper.clamp(size, 0.01f, 4.0f));
    }

    public static DustColorTransitionParticleEffect fade(int from, int to, float size) {
        return new DustColorTransitionParticleEffect(from, to, MathHelper.clamp(size, 0.01f, 4.0f));
    }

    public static BlockStateParticleEffect block(BlockState state) {
        return new BlockStateParticleEffect(ParticleTypes.BLOCK, state);
    }

    // ---------------------------------------------------------------- raw spawning

    /** Particles right in front of a camera turn into huge blobs, so those are skipped. */
    private static boolean nearEyes(ServerWorld w, Vec3d at, double margin) {
        double m2 = margin * margin;
        for (ServerPlayerEntity pl : w.getPlayers()) {
            if (pl.getEyePos().squaredDistanceTo(at) < m2) return true;
        }
        return false;
    }

    private static int density(int count) {
        double d = Config.get().particleDensity;
        if (d >= 0.999) return count;
        double scaled = count * d;
        int n = (int) scaled;
        if (RANDOM.nextDouble() < scaled - n) n++;
        return n;
    }

    /** Random cloud of {@code count} particles around {@code at}. */
    public static void p(ServerWorld w, ParticleEffect e, Vec3d at, int count, double spread, double speed) {
        p(w, e, at, count, spread, spread, spread, speed);
    }

    /** How far from a camera a particle must be: big puffs need a lot more room. */
    private static double clearance(ParticleEffect e) {
        if (e == ParticleTypes.EXPLOSION || e == ParticleTypes.EXPLOSION_EMITTER) return 6.0;
        if (e == ParticleTypes.CLOUD || e == ParticleTypes.LARGE_SMOKE || e == ParticleTypes.POOF) return 3.0;
        return EYE_CLEAR;
    }

    public static void p(ServerWorld w, ParticleEffect e, Vec3d at, int count, double dx, double dy, double dz, double speed) {
        count = density(count);
        if (count <= 0) return;
        double clear = clearance(e);
        double reach = Math.max(dx, Math.max(dy, dz)) * 2.2 + clear;
        if (!nearEyes(w, at, reach)) {
            w.spawnParticles(e, true, false, at.x, at.y, at.z, count, dx, dy, dz, speed);
            return;
        }
        int n = Math.min(count, 60);
        for (int i = 0; i < n; i++) {
            Vec3d q = at.add(RANDOM.nextGaussian() * dx, RANDOM.nextGaussian() * dy, RANDOM.nextGaussian() * dz);
            if (nearEyes(w, q, clear)) continue;
            w.spawnParticles(e, true, false, q.x, q.y, q.z, 1, 0, 0, 0, speed);
        }
    }

    /** One particle that flies in {@code dir} at {@code speed}. */
    public static void vel(ServerWorld w, ParticleEffect e, Vec3d at, Vec3d dir, double speed) {
        if (density(1) == 0 || nearEyes(w, at, clearance(e))) return;
        w.spawnParticles(e, true, false, at.x, at.y, at.z, 0, dir.x, dir.y, dir.z, speed);
    }

    // ---------------------------------------------------------------- shapes

    public static void line(ServerWorld w, ParticleEffect e, Vec3d a, Vec3d b, double step, int countPer, double spread) {
        Vec3d d = b.subtract(a);
        double len = d.length();
        if (len < 1e-4) return;
        Vec3d n = d.multiply(1 / len);
        for (double t = 0; t <= len; t += step) {
            p(w, e, a.add(n.multiply(t)), countPer, spread, 0);
        }
    }

    /** Flat horizontal ring. */
    public static void ring(ServerWorld w, ParticleEffect e, Vec3d c, double r, int points) {
        for (int i = 0; i < points; i++) {
            double a = i * Math.PI * 2 / points;
            p(w, e, new Vec3d(c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r), 1, 0, 0);
        }
    }

    /** Horizontal ring whose particles fly outward. */
    public static void ringOut(ServerWorld w, ParticleEffect e, Vec3d c, double r, int points, double speed) {
        for (int i = 0; i < points; i++) {
            double a = i * Math.PI * 2 / points + RANDOM.nextDouble() * 0.2;
            Vec3d dir = new Vec3d(Math.cos(a), 0.05, Math.sin(a));
            vel(w, e, c.add(dir.multiply(r)), dir, speed);
        }
    }

    /**
     * A crescent of particles in the plane of a slash.
     * {@code basis} = forward, right, up of that slash (see {@link Slash#basis}).
     */
    public static void arc(ServerWorld w, ParticleEffect e, Vec3d center, Vec3d[] basis, double radius, double halfAngle, int points, double jitter) {
        for (int i = 0; i < points; i++) {
            double a = -halfAngle + 2 * halfAngle * i / Math.max(1, points - 1);
            Vec3d pt = center.add(basis[0].multiply(Math.cos(a) * radius - radius)).add(basis[1].multiply(Math.sin(a) * radius));
            p(w, e, pt, 1, jitter, 0);
        }
    }

    // ---------------------------------------------------------------- sounds

    public static void sound(ServerWorld w, Vec3d at, SoundEvent s, float volume, float pitch) {
        w.playSound((Entity) null, at.x, at.y, at.z, s, SoundCategory.PLAYERS, volume, pitch);
    }

    public static void sound(ServerWorld w, Vec3d at, RegistryEntry<SoundEvent> s, float volume, float pitch) {
        w.playSound((Entity) null, at.x, at.y, at.z, s, SoundCategory.PLAYERS, volume, pitch);
    }

    /** Camera shake for every player near {@code at}. */
    public static void shake(ServerWorld w, Vec3d at, float strength, double radius) {
        Net.shake(w, at, strength, radius);
    }
}
