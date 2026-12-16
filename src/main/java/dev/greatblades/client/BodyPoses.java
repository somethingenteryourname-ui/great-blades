package dev.greatblades.client;

import dev.greatblades.Config;
import dev.greatblades.item.Anim;
import dev.greatblades.item.BladeItem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.ArmedEntityRenderState;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import dev.greatblades.item.BladeKind;

import java.util.EnumMap;
import java.util.Map;

/**
 * Third person body animations for the blade moves, layered on top of the vanilla pose.
 * Every track holds, in radians: right arm pitch/yaw/roll, left arm pitch/yaw/roll, body yaw, right leg pitch, left leg pitch.
 * (Arm pitch -1.57 = arm straight forward, -3.1 = straight up.)
 */
public final class BodyPoses {

    // the two-handed grip: both hands meet on the hilt in front of the body
    private static final float GRP = -0.32f, GRY = -0.30f, GLP = -0.45f, GLY = 0.62f;

    private static final Map<Anim, Keyframes> TRACKS = new EnumMap<>(Anim.class);

    static {
        //                         t      rP     rY     rR     lP     lY     lR   body   rLeg   lLeg
        TRACKS.put(Anim.GS_WIDE, new Keyframes(
                new float[]{0.00f, GRP, GRY, 0f, GLP, GLY, 0f, 0f, 0f, 0f},
                new float[]{0.30f, -1.45f, 1.05f, 0f, -1.45f, 1.50f, 0f, 0.55f, 0.25f, -0.25f},
                new float[]{0.40f, -1.50f, 1.10f, 0f, -1.50f, 1.55f, 0f, 0.60f, 0.25f, -0.25f},
                new float[]{0.52f, -1.55f, -1.15f, 0f, -1.55f, -0.55f, 0f, -0.65f, -0.30f, 0.30f},
                new float[]{0.72f, -1.20f, -1.30f, 0f, -1.20f, -0.75f, 0f, -0.70f, -0.30f, 0.30f},
                new float[]{1.00f, -1.10f, -1.25f, 0f, -1.10f, -0.70f, 0f, -0.60f, -0.25f, 0.25f}));
        TRACKS.put(Anim.GS_OVERHEAD, new Keyframes(
                new float[]{0.00f, GRP, GRY, 0f, GLP, GLY, 0f, 0f, 0f, 0f},
                new float[]{0.30f, -3.00f, -0.10f, 0f, -3.00f, 0.25f, 0f, 0f, 0.15f, -0.15f},
                new float[]{0.38f, -3.05f, -0.10f, 0f, -3.05f, 0.25f, 0f, 0f, 0.15f, -0.15f},
                new float[]{0.46f, -0.50f, -0.20f, 0f, -0.55f, 0.50f, 0f, 0f, 0.45f, -0.55f},
                new float[]{0.80f, -0.55f, -0.20f, 0f, -0.60f, 0.50f, 0f, 0f, 0.45f, -0.55f},
                new float[]{1.00f, -0.60f, -0.25f, 0f, -0.65f, 0.55f, 0f, 0f, 0.30f, -0.35f}));
        TRACKS.put(Anim.GS_LEAP, new Keyframes(
                new float[]{0.00f, GRP, GRY, 0f, GLP, GLY, 0f, 0f, 0f, 0f},
                new float[]{0.16f, -2.95f, -0.10f, 0f, -2.95f, 0.25f, 0f, 0f, -0.70f, -0.50f},
                new float[]{0.30f, -3.10f, -0.10f, 0f, -3.10f, 0.25f, 0f, 0f, -0.80f, -0.60f},
                new float[]{0.38f, -0.45f, -0.20f, 0f, -0.50f, 0.50f, 0f, 0f, 0.50f, -0.60f},
                new float[]{0.85f, -0.50f, -0.20f, 0f, -0.55f, 0.50f, 0f, 0f, 0.50f, -0.60f},
                new float[]{1.00f, -0.60f, -0.25f, 0f, -0.65f, 0.55f, 0f, 0f, 0.30f, -0.30f}));
        TRACKS.put(Anim.KT_TRIPLE, new Keyframes(
                new float[]{0.00f, -0.30f, 0.00f, 0f, -0.50f, 0.30f, 0f, 0f, 0f, 0f},
                new float[]{0.05f, -2.40f, 0.75f, 0f, -0.50f, 0.30f, 0f, 0.30f, 0.15f, -0.15f},
                new float[]{0.16f, -0.65f, -0.95f, 0f, -0.50f, 0.30f, 0f, -0.35f, 0.15f, -0.15f},
                new float[]{0.30f, -2.40f, -0.80f, 0f, -0.50f, 0.30f, 0f, -0.30f, -0.15f, 0.15f},
                new float[]{0.43f, -0.65f, 0.95f, 0f, -0.50f, 0.30f, 0f, 0.35f, -0.15f, 0.15f},
                new float[]{0.58f, -1.60f, 1.35f, 0f, -0.50f, 0.30f, 0f, 0.45f, 0.20f, -0.20f},
                new float[]{0.72f, -1.60f, -1.35f, 0f, -0.50f, 0.30f, 0f, -0.55f, 0.20f, -0.20f},
                new float[]{1.00f, -1.40f, -1.20f, 0f, -0.50f, 0.30f, 0f, -0.45f, 0.10f, -0.10f}));
        TRACKS.put(Anim.KT_DASH, new Keyframes(
                new float[]{0.00f, -0.30f, 0.00f, 0f, -0.30f, 0.00f, 0f, 0f, 0f, 0f},
                new float[]{0.12f, -0.95f, -0.95f, 0f, -0.65f, 0.65f, 0f, -0.45f, 0.45f, -0.55f},
                new float[]{0.15f, -0.95f, -0.95f, 0f, -0.65f, 0.65f, 0f, -0.45f, 0.45f, -0.55f},
                new float[]{0.21f, -1.55f, 0.65f, 0f, -0.25f, 0.10f, 0f, 0.35f, 0.55f, -0.65f},
                new float[]{0.52f, -1.55f, 0.70f, 0f, -0.25f, 0.10f, 0f, 0.35f, 0.50f, -0.60f},
                new float[]{0.62f, -0.95f, -0.85f, 0f, -0.60f, 0.60f, 0f, -0.25f, 0.10f, -0.10f},
                new float[]{1.00f, -0.90f, -0.80f, 0f, -0.60f, 0.60f, 0f, -0.20f, 0.05f, -0.05f}));
        TRACKS.put(Anim.KT_FLURRY, new Keyframes(
                new float[]{0.00f, -0.30f, 0.00f, 0f, -0.50f, 0.30f, 0f, 0f, 0f, 0f},
                new float[]{0.06f, -2.40f, 0.90f, 0f, -0.50f, 0.30f, 0f, 0.55f, 0.25f, -0.25f},
                new float[]{0.13f, -0.70f, -1.00f, 0f, -0.50f, 0.30f, 0f, -0.55f, 0.25f, -0.25f},
                new float[]{0.20f, -1.60f, 1.40f, 0f, -0.50f, 0.30f, 0f, 0.65f, 0.25f, -0.25f},
                new float[]{0.27f, -1.60f, -1.40f, 0f, -0.50f, 0.30f, 0f, -0.65f, 0.25f, -0.25f},
                new float[]{0.34f, -2.50f, -0.70f, 0f, -0.50f, 0.30f, 0f, -0.40f, 0.25f, -0.25f},
                new float[]{0.41f, -0.60f, 0.90f, 0f, -0.50f, 0.30f, 0f, 0.50f, 0.25f, -0.25f},
                new float[]{0.48f, -1.60f, -1.40f, 0f, -0.50f, 0.30f, 0f, -0.65f, 0.25f, -0.25f},
                new float[]{0.55f, -1.60f, 1.40f, 0f, -0.50f, 0.30f, 0f, 0.65f, 0.25f, -0.25f},
                new float[]{0.62f, -2.40f, 0.80f, 0f, -0.50f, 0.30f, 0f, 0.45f, 0.25f, -0.25f},
                new float[]{0.69f, -0.70f, -1.00f, 0f, -0.50f, 0.30f, 0f, -0.55f, 0.25f, -0.25f},
                new float[]{0.76f, -0.40f, 0.20f, 0f, -0.40f, 0.20f, 0f, 0.00f, 0.40f, -0.50f},
                new float[]{0.84f, -3.05f, 0.15f, 0f, -0.40f, 0.20f, 0f, 0.00f, 0.10f, -0.10f},
                new float[]{1.00f, -3.00f, 0.15f, 0f, -0.40f, 0.20f, 0f, 0.00f, 0.05f, -0.05f}));
        TRACKS.put(Anim.DUAL_CROSS, new Keyframes(
                new float[]{0.00f, -0.30f, 0.00f, 0f, -0.30f, 0.00f, 0f, 0f, 0f, 0f},
                new float[]{0.30f, -2.60f, -0.55f, 0f, -2.60f, 0.55f, 0f, 0f, 0.20f, -0.20f},
                new float[]{0.40f, -2.65f, -0.60f, 0f, -2.65f, 0.60f, 0f, 0f, 0.20f, -0.20f},
                new float[]{0.54f, -0.80f, 1.05f, 0f, -0.80f, -1.05f, 0f, 0f, 0.35f, -0.40f},
                new float[]{1.00f, -0.90f, 1.00f, 0f, -0.90f, -1.00f, 0f, 0f, 0.25f, -0.25f}));
        TRACKS.put(Anim.DUAL_SPIN, new Keyframes(
                new float[]{0.00f, -0.30f, 0.00f, 0f, -0.30f, 0.00f, 0f, 0f, 0f, 0f},
                new float[]{0.10f, -1.50f, 1.25f, 0f, -1.50f, -1.25f, 0f, 0f, 0.20f, -0.20f},
                new float[]{0.90f, -1.50f, 1.25f, 0f, -1.50f, -1.25f, 0f, 25.13f, 0.20f, -0.20f},
                new float[]{1.00f, -1.20f, 1.00f, 0f, -1.20f, -1.00f, 0f, 25.13f, 0.10f, -0.10f}));
        TRACKS.put(Anim.DUAL_CHAIN, new Keyframes(
                new float[]{0.00f, -0.30f, 0.00f, 0f, -0.30f, 0.00f, 0f, 0f, 0f, 0f},
                new float[]{0.08f, -2.40f, 0.70f, 0f, -0.50f, -0.30f, 0f, 0.30f, 0.30f, -0.30f},
                new float[]{0.16f, -0.60f, -0.90f, 0f, -2.40f, -0.70f, 0f, -0.30f, -0.30f, 0.30f},
                new float[]{0.24f, -2.40f, -0.80f, 0f, -0.60f, 0.90f, 0f, 0.30f, 0.30f, -0.30f},
                new float[]{0.32f, -0.70f, 0.95f, 0f, -2.40f, 0.80f, 0f, -0.30f, -0.30f, 0.30f},
                new float[]{0.40f, -1.60f, 1.30f, 0f, -1.60f, -1.30f, 0f, 0.00f, 0.30f, -0.30f},
                new float[]{0.48f, -1.60f, -1.20f, 0f, -1.60f, 1.20f, 0f, 0.00f, -0.30f, 0.30f},
                new float[]{0.56f, -2.40f, 0.70f, 0f, -0.50f, -0.30f, 0f, 0.30f, 0.30f, -0.30f},
                new float[]{0.64f, -0.60f, -0.90f, 0f, -2.40f, -0.70f, 0f, -0.30f, -0.30f, 0.30f},
                new float[]{0.76f, -2.70f, -0.55f, 0f, -2.70f, 0.55f, 0f, 0.00f, 0.20f, -0.20f},
                new float[]{0.86f, -0.80f, 1.05f, 0f, -0.80f, -1.05f, 0f, 0.00f, 0.40f, -0.45f},
                new float[]{1.00f, -0.90f, 1.00f, 0f, -0.90f, -1.00f, 0f, 0.00f, 0.30f, -0.30f}));
        // chiburi: a quick flick and twirl of the blade (only for mastered fighters, after a move)
        TRACKS.put(Anim.FLOURISH, new Keyframes(
                new float[]{0.00f, -0.50f, 0.00f, 0f, -0.30f, 0.00f, 0f, 0f, 0f, 0f},
                new float[]{0.30f, -1.95f, 0.75f, 0f, -0.30f, 0.00f, 0f, 0.20f, 0f, 0f},
                new float[]{0.58f, -0.25f, -0.35f, 0f, -0.30f, 0.00f, 0f, -0.10f, 0f, 0f},
                new float[]{1.00f, -0.30f, -0.30f, 0f, -0.30f, 0.00f, 0f, 0.00f, 0f, 0f}));
        TRACKS.put(Anim.RAISE, new Keyframes(
                new float[]{0.00f, -0.30f, 0.00f, 0f, 0.00f, 0.00f, 0f, 0f, 0f, 0f},
                new float[]{0.18f, -3.05f, 0.10f, 0f, 0.00f, 0.00f, -0.25f, 0f, 0f, 0f},
                new float[]{1.00f, -3.05f, 0.10f, 0f, 0.00f, 0.00f, -0.25f, 0f, 0f, 0f}));
    }

    private BodyPoses() {
    }

    public static void apply(BipedEntityModel<?> model, BipedEntityRenderState state, int entityId) {
        Config cfg = Config.get();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        Entity e = mc.world.getEntityById(entityId);
        if (!(e instanceof PlayerEntity player)) return;
        ItemStack main = player.getMainHandStack();
        BladeItem blade = main.getItem() instanceof BladeItem b ? b : null;
        float skill = ClientMastery.skill(entityId);

        // 1) a blade move (or flourish) is playing
        ClientAnims.Playing playing = cfg.bodyAnimations ? ClientAnims.get(entityId) : null;
        if (playing != null) {
            Keyframes track = TRACKS.get(playing.anim());
            if (track == null) return;
            float t = playing.progress(System.currentTimeMillis());
            float w = Keyframes.envelope(t, 0.06f, 0.18f);
            float[] v = track.at(t);
            // beginners move stiffer and smaller, masters use the full motion
            float amp = 0.8f + 0.2f * skill;
            for (int i = 0; i < 6; i++) v[i] *= amp;
            boolean mirror = playing.anim() == Anim.FLOURISH && blade != null && blade.isTwin();
            pose(model, v, w);
            if (mirror) {
                model.leftArm.pitch = model.rightArm.pitch;
                model.leftArm.yaw = -model.rightArm.yaw;
            }
            return;
        }

        // 2) a normal attack swing with a blade: a real cut instead of the vanilla arm flap
        SwingTracker.Swing swing = cfg.bodyAnimations && blade != null ? SwingTracker.get(entityId) : null;
        if (swing != null) {
            poseSwing(model, swing, blade);
            return;
        }

        // 3) idle: hold a greatsword with both hands (unless using an item, swimming, gliding or riding)
        if (!cfg.twoHandedGreatswordGrip || blade == null || !blade.isGreatsword()) return;
        Object s = state;
        if (s instanceof ArmedEntityRenderState armed && armed.handSwingProgress > 0) return;
        if (state.isUsingItem || state.isSwimming || state.isGliding || state.hasVehicle) return;
        if (!player.getOffHandStack().isEmpty()) return;
        float sway = model.rightArm.pitch * 0.25f; // keep a little of the walking swing
        model.rightArm.pitch = GRP + sway;
        model.rightArm.yaw = GRY;
        model.leftArm.pitch = GLP + sway;
        model.leftArm.yaw = GLY;
        model.leftArm.roll = 0;
        model.rightArm.roll = 0;
    }

    /** wind-up, fast strike, follow-through */
    private static void poseSwing(BipedEntityModel<?> m, SwingTracker.Swing sw, BladeItem blade) {
        float t = sw.progress(System.currentTimeMillis());
        float wu = sw.windup();
        float strikeEnd = wu + 0.2f;
        float[] a = sw.cut().tpStart, b = sw.cut().tpEnd;
        float f;
        if (t < wu) f = 0;
        else if (t < strikeEnd) {
            float x = (t - wu) / (strikeEnd - wu);
            // masters accelerate hard into the cut; beginners swing evenly
            float sharp = 1.0f + 1.6f * sw.skill();
            f = (float) Math.pow(x, sharp) / (float) (Math.pow(x, sharp) + Math.pow(1 - x, sharp));
        } else f = 1;
        float amp = sw.amplitude();
        float rP = Keyframes.lerp(a[0], b[0], f) * amp;
        float rY = Keyframes.lerp(a[1], b[1], f) * amp;
        float body = Keyframes.lerp(a[2], b[2], f) * amp;
        // beginners wobble a little after the cut
        if (t > strikeEnd && sw.skill() < 0.4f) rP += (float) Math.sin((t - strikeEnd) * 40) * 0.08f * (1 - t);
        float w = Keyframes.envelope(t, Math.max(0.05f, wu * 0.9f), 0.28f);
        float step = f * (0.2f + 0.15f * sw.skill());
        float[] v;
        if (blade.isGreatsword()) {
            v = new float[]{rP, rY, 0, rP - 0.05f, rY + 0.55f, 0, body, -step, step};
        } else if (sw.offhand()) {
            v = new float[]{-0.45f, -0.25f, 0, rP, -rY, 0, -body, step, -step};
        } else {
            v = new float[]{rP, rY, 0, -0.45f, 0.25f, 0, body, -step, step};
        }
        pose(m, v, w);
    }

    private static void pose(BipedEntityModel<?> m, float[] v, float w) {
        blend(m.rightArm, v[0], v[1], v[2], w);
        blend(m.leftArm, v[3], v[4], v[5], w);
        float bodyYaw = Keyframes.lerp(m.body.yaw, v[6], w);
        m.body.yaw = bodyYaw;
        // arms follow the turning body (same math vanilla uses for its swing)
        float sin = (float) Math.sin(bodyYaw), cos = (float) Math.cos(bodyYaw);
        m.rightArm.originZ = sin * 5.0f;
        m.rightArm.originX = -cos * 5.0f;
        m.leftArm.originZ = -sin * 5.0f;
        m.leftArm.originX = cos * 5.0f;
        m.rightArm.yaw += bodyYaw * w;
        m.leftArm.yaw += bodyYaw * w;
        m.rightLeg.pitch = Keyframes.lerp(m.rightLeg.pitch, v[7], w);
        m.leftLeg.pitch = Keyframes.lerp(m.leftLeg.pitch, v[8], w);
    }

    private static void blend(ModelPart part, float pitch, float yaw, float roll, float w) {
        part.pitch = Keyframes.lerp(part.pitch, pitch, w);
        part.yaw = Keyframes.lerp(part.yaw, yaw, w);
        part.roll = Keyframes.lerp(part.roll, roll, w);
    }
}
