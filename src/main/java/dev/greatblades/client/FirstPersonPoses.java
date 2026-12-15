package dev.greatblades.client;

import dev.greatblades.Config;
import dev.greatblades.item.Anim;
import dev.greatblades.item.BladeItem;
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
        TRACKS.put(Anim.RAISE, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.18f, 70f, 0f, 0f, 0f, 0.30f, 0.10f},
                new float[]{1.00f, 70f, 0f, 0f, 0f, 0.30f, 0.10f}));
    }

    private FirstPersonPoses() {
    }

    public static void apply(AbstractClientPlayerEntity player, Hand hand, ItemStack item, MatrixStack matrices, float tickProgress) {
        if (hand != Hand.MAIN_HAND || !Config.get().firstPersonAnimations) return;
        if (!(item.getItem() instanceof BladeItem)) return;
        ClientAnims.Playing playing = ClientAnims.get(player.getId());
        if (playing == null) return;
        Keyframes track = TRACKS.get(playing.anim());
        if (track == null) return;
        float t = playing.progress(System.currentTimeMillis());
        float w = Keyframes.envelope(t, 0.05f, 0.2f);
        float[] v = track.at(t);
        matrices.translate(v[3] * w, v[4] * w, v[5] * w);
        float d = (float) (Math.PI / 180.0) * w;
        matrices.multiply(new Quaternionf().rotationXYZ(v[0] * d, v[1] * d, v[2] * d));
    }
}
