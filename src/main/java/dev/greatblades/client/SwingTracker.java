package dev.greatblades.client;

import dev.greatblades.ability.Slash;
import dev.greatblades.item.BladeItem;
import dev.greatblades.item.BladeKind;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Map;

/**
 * Real blade swings for normal attacks. Every time a player swings a blade, a proper cut is played instead of the
 * vanilla arm flap: a wind-up, a fast strike and a follow-through, chained into combos.
 * Low mastery: two simple, slightly clumsy diagonal cuts. Higher mastery unlocks horizontal cuts (3), overhead
 * chops (6), rising cuts and thrusts (9), and makes every swing wider, faster and cleaner, with an air-cut trail.
 */
public final class SwingTracker {

    /** One cut. Third person: right arm pitch/yaw and body yaw, start then end. First person: rotX/Y/Z (deg), x/y/z, start then end. */
    public enum Cut {
        DIAGONAL_DOWN(new float[]{-2.6f, 0.75f, 0.35f}, new float[]{-0.45f, -0.95f, -0.40f},
                new float[]{40, -35, -40, 0.10f, 0.15f, 0}, new float[]{-32, 48, 38, -0.15f, -0.12f, -0.10f}, 40),
        DIAGONAL_BACK(new float[]{-2.4f, -0.85f, -0.30f}, new float[]{-0.50f, 0.95f, 0.40f},
                new float[]{40, 35, 40, -0.10f, 0.15f, 0}, new float[]{-32, -48, -38, 0.12f, -0.12f, -0.10f}, -40),
        HORIZONTAL(new float[]{-1.5f, 1.35f, 0.50f}, new float[]{-1.5f, -1.35f, -0.60f},
                new float[]{5, -58, -10, 0.12f, 0, 0}, new float[]{5, 72, 10, -0.12f, 0, -0.10f}, 0),
        OVERHEAD(new float[]{-3.05f, -0.10f, 0f}, new float[]{-0.45f, -0.20f, 0f},
                new float[]{75, 5, 0, 0, 0.30f, 0.15f}, new float[]{-42, 5, 0, 0, -0.12f, -0.10f}, 90),
        RISING(new float[]{-0.40f, -0.95f, -0.40f}, new float[]{-2.85f, 0.55f, 0.35f},
                new float[]{-35, 30, 30, -0.05f, -0.15f, 0}, new float[]{72, -20, -20, 0.05f, 0.28f, 0.05f}, -60),
        THRUST(new float[]{-1.10f, 0.25f, 0.30f}, new float[]{-1.62f, -0.05f, -0.20f},
                new float[]{0, 0, 0, 0.02f, 0, 0.22f}, new float[]{6, 0, 0, -0.06f, 0.05f, -0.48f}, Float.NaN);

        final float[] tpStart, tpEnd, fpStart, fpEnd;
        /** Roll of the air-cut trail in degrees (NaN = a straight line for thrusts). */
        final float trailRoll;

        Cut(float[] tpStart, float[] tpEnd, float[] fpStart, float[] fpEnd, float trailRoll) {
            this.tpStart = tpStart;
            this.tpEnd = tpEnd;
            this.fpStart = fpStart;
            this.fpEnd = fpEnd;
            this.trailRoll = trailRoll;
        }
    }

    /** The order cuts are chained in a combo (as many as your mastery has unlocked). */
    private static final Cut[] ORDER = {Cut.DIAGONAL_DOWN, Cut.DIAGONAL_BACK, Cut.HORIZONTAL, Cut.OVERHEAD, Cut.RISING, Cut.THRUST};

    public record Swing(Cut cut, long startMs, float durationMs, boolean offhand, BladeKind kind, float skill, int color) {
        public float progress(long now) {
            return (now - startMs) / durationMs;
        }

        /** Fraction of the swing spent winding up: clumsy beginners wind up longer. */
        public float windup() {
            return 0.36f - 0.16f * skill;
        }

        /** How far the swing reaches (beginners swing shorter). */
        public float amplitude() {
            return 0.72f + 0.28f * skill;
        }
    }

    private static final Map<Integer, Swing> ACTIVE = new HashMap<>();
    private static final Map<Integer, Integer> COMBO = new HashMap<>();
    private static final Map<Integer, Long> LAST = new HashMap<>();
    private static final Map<Integer, Integer> LAST_TICKS = new HashMap<>();
    private static final Map<Integer, Boolean> WAS = new HashMap<>();
    private static final Map<Integer, Boolean> TRAILED = new HashMap<>();

    private SwingTracker() {
    }

    public static Swing get(int entityId) {
        Swing s = ACTIVE.get(entityId);
        if (s == null) return null;
        if (s.progress(System.currentTimeMillis()) >= 1f) {
            ACTIVE.remove(entityId);
            return null;
        }
        return s;
    }

    public static void tick(MinecraftClient mc) {
        if (mc.world == null) return;
        long now = System.currentTimeMillis();
        for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
            int id = p.getId();
            boolean swinging = p.handSwinging;
            int ticks = p.handSwingTicks;
            boolean was = WAS.getOrDefault(id, false);
            int lastTicks = LAST_TICKS.getOrDefault(id, 0);
            WAS.put(id, swinging);
            LAST_TICKS.put(id, ticks);
            boolean newSwing = swinging && (!was || ticks < lastTicks);
            if (newSwing && p.preferredHand == Hand.MAIN_HAND && p.getMainHandStack().getItem() instanceof BladeItem blade) {
                start(p, blade, now);
            }
            // the air-cut trail at the moment of the strike
            Swing s = get(id);
            if (s != null && !TRAILED.getOrDefault(id, true) && s.progress(now) >= s.windup()) {
                TRAILED.put(id, true);
                trail(mc, p, s);
            }
        }
    }

    private static void start(AbstractClientPlayerEntity p, BladeItem blade, long now) {
        int id = p.getId();
        int level = ClientMastery.level(id, blade.kind);
        float skill = level / 10f;
        int unlocked = level >= 9 ? 6 : level >= 6 ? 4 : level >= 3 ? 3 : 2;
        Long last = LAST.get(id);
        int combo = (last == null || now - last > 1300) ? 0 : COMBO.getOrDefault(id, 0) + 1;
        COMBO.put(id, combo);
        LAST.put(id, now);
        Cut cut = ORDER[combo % unlocked];
        float base = switch (blade.kind) {
            case GREATSWORD -> 600f;
            case KATANA -> 380f;
            case DUAL -> 340f;
        };
        float duration = base * (1f - 0.22f * skill);
        boolean offhand = blade.isTwin() && combo % 2 == 1;
        ACTIVE.put(id, new Swing(cut, now, duration, offhand, blade.kind, skill, blade.color));
        TRAILED.put(id, false);
    }

    private static void trail(MinecraftClient mc, AbstractClientPlayerEntity p, Swing s) {
        if (mc.world == null || mc.player == null || p.squaredDistanceTo(mc.player) > 48 * 48) return;
        Vec3d eye = p.getEyePos();
        float yaw = p.getYaw();
        boolean master = s.skill() >= 0.5f;
        int color = master ? s.color() : 0xEEF2F6;
        float size = 0.3f + 0.32f * s.skill();
        double reach = s.kind() == BladeKind.GREATSWORD ? 1.9 : 1.5;
        if (Float.isNaN(s.cut().trailRoll)) {
            Vec3d f = Vec3d.fromPolar(p.getPitch(), yaw);
            for (int i = 0; i < 8; i++) {
                Vec3d at = eye.add(0, -0.3, 0).add(f.multiply(0.8 + i * 0.22));
                mc.world.addParticleClient(new DustParticleEffect(color, size), at.x, at.y, at.z, 0, 0, 0);
            }
            return;
        }
        double roll = Math.toRadians(s.cut().trailRoll) * (s.offhand() ? -1 : 1);
        Vec3d[] b = Slash.basis(yaw, Math.max(-30f, Math.min(30f, p.getPitch())), roll);
        Vec3d center = eye.add(0, -0.25, 0).add(b[0].multiply(0.35));
        int points = 12 + (int) (s.skill() * 14);
        for (int i = 0; i < points; i++) {
            double a = -1.0 + 2.0 * i / (points - 1);
            Vec3d at = center.add(b[0].multiply(Math.cos(a) * reach)).add(b[1].multiply(Math.sin(a) * reach));
            mc.world.addParticleClient(new DustParticleEffect(color, size), at.x, at.y, at.z, 0, 0, 0);
        }
        if (s.skill() >= 0.9f) {
            Vec3d tip = center.add(b[0].multiply(reach));
            mc.world.addParticleClient(ParticleTypes.CRIT, tip.x, tip.y, tip.z, 0, 0.05, 0);
        }
    }

    public static void clear() {
        ACTIVE.clear();
        COMBO.clear();
        LAST.clear();
        LAST_TICKS.clear();
        WAS.clear();
        TRAILED.clear();
    }
}
