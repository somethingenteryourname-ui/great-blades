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

import java.util.EnumMap;
import java.util.Map;

/**
 * Third person body animations for the blade moves, layered on top of the vanilla pose.
 * Every track holds, in radians: right arm pitch/yaw/roll, left arm pitch/yaw/roll, body yaw, right leg pitch, left leg pitch.
 * (Arm pitch -1.57 = arm straight forward, -3.1 = straight up.)
 */
public final class BodyPoses {

    // the two-handed grip: both hands meet on the hilt in front of the body
    private static final float GRP = -0.62f, GRY = -0.28f, GLP = -0.72f, GLY = 0.58f;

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

        ClientAnims.Playing playing = cfg.bodyAnimations ? ClientAnims.get(entityId) : null;
        if (playing != null) {
            Keyframes track = TRACKS.get(playing.anim());
            if (track == null) return;
            float t = playing.progress(System.currentTimeMillis());
            float w = Keyframes.envelope(t, 0.06f, 0.18f);
            float[] v = track.at(t);
            pose(model, v, w);
            return;
        }

        // idle: hold a greatsword with both hands (unless swinging, using an item, swimming, gliding or riding)
        if (!cfg.twoHandedGreatswordGrip) return;
        Object s = state;
        if (s instanceof ArmedEntityRenderState armed && armed.handSwingProgress > 0) return;
        if (state.isUsingItem || state.isSwimming || state.isGliding || state.hasVehicle) return;
        Entity e = mc.world.getEntityById(entityId);
        if (!(e instanceof PlayerEntity player)) return;
        ItemStack main = player.getMainHandStack();
        if (!(main.getItem() instanceof BladeItem blade) || !blade.isGreatsword()) return;
        if (!player.getOffHandStack().isEmpty()) return;
        float sway = model.rightArm.pitch * 0.25f; // keep a little of the walking swing
        model.rightArm.pitch = GRP + sway;
        model.rightArm.yaw = GRY;
        model.leftArm.pitch = GLP + sway;
        model.leftArm.yaw = GLY;
        model.leftArm.roll = 0;
        model.rightArm.roll = 0;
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
