package dev.greatblades.client;

import dev.greatblades.Config;
import dev.greatblades.item.Anim;
import dev.greatblades.item.BladeItem;
import dev.greatblades.item.OffhandBladeItem;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.joml.Quaternionf;

import java.util.EnumMap;
import java.util.Map;

/**
 * First person blade moves: the held blade is swung around the camera.
 * Tracks: rotation X (up/down), Y (left/right), Z (tilt) in degrees, then x/y/z offset in blocks.
 * Positive X lifts the blade up, positive Y swings it to the left.
 */
public final class FirstPersonPoses {

    private static final Map<Anim, Keyframes> TRACKS = new EnumMap<>(Anim.class);

    static {
        //                                  t     rotX    rotY   rotZ    x      y      z
        TRACKS.put(Anim.GS_WIDE, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.30f, 8f, -40f, -20f, 0.15f, 0.05f, 0.10f},
                new float[]{0.40f, 10f, -45f, -22f, 0.15f, 0.05f, 0.10f},
                new float[]{0.52f, 4f, 70f, 25f, -0.10f, 0f, -0.10f},
                new float[]{0.75f, 0f, 75f, 25f, -0.10f, -0.05f, -0.05f},
                new float[]{1.00f, 0f, 60f, 20f, -0.05f, -0.05f, 0f}));
        TRACKS.put(Anim.GS_OVERHEAD, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.32f, 70f, 10f, 0f, -0.05f, 0.25f, 0.15f},
                new float[]{0.40f, 75f, 10f, 0f, -0.05f, 0.28f, 0.15f},
                new float[]{0.47f, -40f, 5f, 0f, -0.05f, -0.10f, -0.10f},
                new float[]{0.80f, -38f, 5f, 0f, -0.05f, -0.10f, -0.10f},
                new float[]{1.00f, -25f, 0f, 0f, 0f, -0.05f, 0f}));
        TRACKS.put(Anim.GS_LEAP, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.18f, 70f, 10f, 0f, -0.05f, 0.25f, 0.15f},
                new float[]{0.31f, 78f, 10f, 0f, -0.05f, 0.30f, 0.15f},
                new float[]{0.38f, -45f, 5f, 0f, -0.05f, -0.12f, -0.10f},
                new float[]{0.85f, -42f, 5f, 0f, -0.05f, -0.12f, -0.10f},
                new float[]{1.00f, -25f, 0f, 0f, 0f, -0.05f, 0f}));
        TRACKS.put(Anim.KT_TRIPLE, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.05f, 45f, -30f, -35f, 0.05f, 0.15f, 0f},
                new float[]{0.16f, -25f, 45f, 30f, -0.10f, -0.05f, -0.10f},
                new float[]{0.30f, 45f, 35f, 35f, -0.10f, 0.15f, 0f},
                new float[]{0.43f, -25f, -45f, -30f, 0.05f, -0.05f, -0.10f},
                new float[]{0.58f, 5f, -55f, -10f, 0.10f, 0f, 0f},
                new float[]{0.72f, 5f, 70f, 10f, -0.10f, 0f, -0.10f},
                new float[]{1.00f, 0f, 55f, 8f, -0.05f, 0f, 0f}));
        TRACKS.put(Anim.KT_DASH, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.12f, -10f, 50f, 40f, -0.15f, -0.15f, 0.10f},
                new float[]{0.15f, -10f, 50f, 40f, -0.15f, -0.15f, 0.10f},
                new float[]{0.21f, 5f, -50f, -15f, 0.15f, 0.05f, -0.20f},
                new float[]{0.52f, 5f, -50f, -15f, 0.15f, 0.05f, -0.20f},
                new float[]{0.62f, -20f, 40f, 40f, -0.10f, -0.15f, 0.05f},
                new float[]{1.00f, -15f, 30f, 30f, -0.05f, -0.10f, 0f}));
        TRACKS.put(Anim.KT_FLURRY, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.06f, 45f, -35f, -35f, 0.05f, 0.15f, 0f},
                new float[]{0.13f, -25f, 45f, 30f, -0.10f, -0.05f, -0.10f},
                new float[]{0.20f, 5f, -60f, -10f, 0.10f, 0f, 0f},
                new float[]{0.27f, 5f, 70f, 10f, -0.10f, 0f, -0.10f},
                new float[]{0.34f, 45f, 35f, 35f, -0.10f, 0.15f, 0f},
                new float[]{0.41f, -25f, -45f, -30f, 0.05f, -0.05f, -0.10f},
                new float[]{0.48f, 5f, 70f, 10f, -0.10f, 0f, -0.10f},
                new float[]{0.55f, 5f, -60f, -10f, 0.10f, 0f, 0f},
                new float[]{0.62f, 45f, -30f, -35f, 0.05f, 0.15f, 0f},
                new float[]{0.69f, -25f, 45f, 30f, -0.10f, -0.05f, -0.10f},
                new float[]{0.76f, -30f, 0f, 0f, 0f, -0.15f, 0f},
                new float[]{0.84f, 80f, 0f, 0f, 0f, 0.30f, 0.10f},
                new float[]{1.00f, 75f, 0f, 0f, 0f, 0.28f, 0.10f}));
        TRACKS.put(Anim.DUAL_CROSS, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.30f, 60f, 25f, 35f, -0.12f, 0.25f, 0.10f},
                new float[]{0.40f, 62f, 28f, 38f, -0.14f, 0.27f, 0.10f},
                new float[]{0.54f, -20f, -50f, -30f, 0.15f, -0.10f, -0.10f},
                new float[]{1.00f, -15f, -40f, -25f, 0.10f, -0.08f, 0f}));
        TRACKS.put(Anim.DUAL_SPIN, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.10f, 5f, -40f, -60f, 0.15f, 0.05f, 0f},
                new float[]{0.50f, 5f, 40f, -60f, -0.10f, 0.05f, 0f},
                new float[]{0.90f, 5f, -40f, -60f, 0.15f, 0.05f, 0f},
                new float[]{1.00f, 0f, 0f, -20f, 0f, 0f, 0f}));
        TRACKS.put(Anim.DUAL_CHAIN, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.08f, 45f, -30f, -35f, 0.05f, 0.15f, 0f},
                new float[]{0.16f, -25f, 45f, 30f, -0.10f, -0.05f, -0.10f},
                new float[]{0.24f, 45f, 35f, 35f, -0.10f, 0.15f, 0f},
                new float[]{0.32f, -25f, -45f, -30f, 0.05f, -0.05f, -0.10f},
                new float[]{0.40f, 5f, -60f, -10f, 0.10f, 0f, 0f},
                new float[]{0.48f, 5f, 70f, 10f, -0.10f, 0f, -0.10f},
                new float[]{0.56f, 45f, -30f, -35f, 0.05f, 0.15f, 0f},
                new float[]{0.64f, -25f, 45f, 30f, -0.10f, -0.05f, -0.10f},
                new float[]{0.76f, 60f, 25f, 35f, -0.12f, 0.25f, 0.10f},
                new float[]{0.86f, -20f, -50f, -30f, 0.15f, -0.10f, -0.10f},
                new float[]{1.00f, -15f, -40f, -25f, 0.10f, -0.08f, 0f}));
        TRACKS.put(Anim.RAISE, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.18f, 70f, 0f, 0f, 0f, 0.30f, 0.10f},
                new float[]{1.00f, 70f, 0f, 0f, 0f, 0.30f, 0.10f}));
    }

    private FirstPersonPoses() {
    }

    public static void apply(AbstractClientPlayerEntity player, Hand hand, ItemStack item, MatrixStack matrices, float tickProgress) {
        if (!Config.get().firstPersonAnimations) return;
        boolean offBlade = item.getItem() instanceof OffhandBladeItem;
        if (!(item.getItem() instanceof BladeItem) && !offBlade) return;
        boolean off = hand == Hand.OFF_HAND;
        long now = System.currentTimeMillis();
        float skill = ClientMastery.skill(player.getId());
        float side = off ? -1f : 1f;

        // 1) a move (or the flourish)
        ClientAnims.Playing playing = ClientAnims.get(player.getId());
        if (playing != null) {
            float t = playing.progress(now);
            if (playing.anim() == Anim.FLOURISH) {
                // twirl the blade around your hand: once, twice for a full master
                float turns = skill >= 0.8f ? 2f : 1f;
                float f = smooth(Math.min(1f, t / 0.85f));
                matrices.translate(0.56f * side, -0.52f, -0.72f);
                matrices.multiply(new Quaternionf().rotationX((float) (-Math.PI * 2 * turns * f)));
                matrices.translate(-0.56f * side, 0.52f, 0.72f);
                return;
            }
            boolean twinAnim = playing.anim() == Anim.DUAL_CROSS || playing.anim() == Anim.DUAL_SPIN || playing.anim() == Anim.DUAL_CHAIN;
            if (off && !twinAnim) return;
            Keyframes track = TRACKS.get(playing.anim());
            if (track == null) return;
            float w = Keyframes.envelope(t, 0.05f, 0.2f) * (0.8f + 0.2f * skill);
            apply(matrices, track.at(t), w, side);
            return;
        }

        // 2) a normal attack swing: a real cut
        SwingTracker.Swing sw = SwingTracker.get(player.getId());
        if (sw == null || sw.offhand() != off) return;
        float t = sw.progress(now);
        float wu = sw.windup();
        float strikeEnd = wu + 0.2f;
        float f;
        if (t < wu) f = 0;
        else if (t < strikeEnd) {
            float x = (t - wu) / (strikeEnd - wu);
            float sharp = 1.0f + 1.6f * sw.skill();
            f = (float) (Math.pow(x, sharp) / (Math.pow(x, sharp) + Math.pow(1 - x, sharp)));
        } else f = 1;
        float[] a = sw.cut().fpStart, b = sw.cut().fpEnd;
        float[] v = new float[6];
        for (int i = 0; i < 6; i++) v[i] = Keyframes.lerp(a[i], b[i], f) * sw.amplitude();
        float w = Keyframes.envelope(t, Math.max(0.05f, wu * 0.9f), 0.28f);
        apply(matrices, v, w, side);
    }

    private static float smooth(float x) {
        return x * x * (3 - 2 * x);
    }

    /** v = rotX, rotY, rotZ (degrees), x, y, z; mirrored for the off hand. */
    private static void apply(MatrixStack matrices, float[] v, float w, float side) {
        matrices.translate(v[3] * w * side, v[4] * w, v[5] * w);
        float d = (float) (Math.PI / 180.0) * w;
        matrices.multiply(new Quaternionf().rotationXYZ(v[0] * d, v[1] * d * side, v[2] * d * side));
    }
}
