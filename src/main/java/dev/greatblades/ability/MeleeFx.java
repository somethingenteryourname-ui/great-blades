package dev.greatblades.ability;

import dev.greatblades.fx.Vfx;
import dev.greatblades.item.BladeItem;
import dev.greatblades.util.Fx;
import dev.greatblades.util.Targets;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Normal hits with a blade: a slash shows up across the target, plus Aftershock and the legendary edges. */
public final class MeleeFx {

    private static final Map<UUID, Long> AFTERSHOCK_READY = new HashMap<>();
    private static final Map<UUID, Integer> SWING_SIDE = new HashMap<>();

    private MeleeFx() {
    }

    public static void onHit(ServerPlayerEntity p, ItemStack stack, BladeItem blade, LivingEntity target) {
        Ctx c = Ctx.of(p, stack, blade);
        Vec3d at = target.getBoundingBox().getCenter();
        boolean big = blade.isGreatsword();

        // alternate the swing direction so hits look like real combos
        int side = SWING_SIDE.merge(p.getUuid(), 1, (a, b) -> a == 1 ? -1 : 1);
        double roll = Math.toRadians(big ? 20 : 35) * side + Fx.rand(-0.15, 0.15);
        float width = (float) ((big ? 3.6 : 2.6) * Math.max(1.0, target.getHeight() / 1.8));
        Vec3d front = at.subtract(c.look().multiply(0.35));
        Slash.flash(c, Vfx.Sprite.SLASH, front, p.getYaw(), p.getPitch() * 0.6f, roll, width, blade.color, 1, 1, 2);
        if (blade.isTwin()) Slash.flash(c, Vfx.Sprite.SLASH, front, p.getYaw(), p.getPitch() * 0.6f, -roll, width * 0.9f, blade.accent, 1, 1, 2);
        Mastery.add(p, blade.kind, 2);
        Fx.p(c.w(), Fx.dust(blade.color, big ? 1.5f : 1.0f), at, big ? 14 : 8, 0.35, 0.05);
        Fx.p(c.w(), ParticleTypes.SWEEP_ATTACK, at, 1, 0.1, 0);
        if (big) {
            Fx.sound(c.w(), at, SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 0.7f, 0.6f);
            Fx.p(c.w(), ParticleTypes.CRIT, at, 10, 0.3, 0.3);
        }

        if (c.legendary()) {
            if (big) {
                target.setOnFireFor(4f);
                Fx.p(c.w(), ParticleTypes.FLAME, at, 12, 0.3, 0.05);
            } else {
                target.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                        net.minecraft.entity.effect.StatusEffects.SLOWNESS, 40, 2, false, true));
                Fx.p(c.w(), ParticleTypes.REVERSE_PORTAL, at, 14, 0.3, 0.05);
            }
        }

        // Aftershock: a small shockwave from the target (once every 2.5 seconds)
        if (c.aftershock() > 0) {
            long now = Moves.now();
            Long ready = AFTERSHOCK_READY.get(p.getUuid());
            if (ready == null || ready <= now) {
                AFTERSHOCK_READY.put(p.getUuid(), now + 50);
                int lvl = c.aftershock();
                double r = 2.5 + lvl;
                Vec3d g = target.getEntityPos().add(0, 0.15, 0);
                Fx.ringOut(c.w(), Fx.dust(blade.color, 1.4f), g, 0.4, 30, 0.35 + lvl * 0.08);
                Fx.ringOut(c.w(), ParticleTypes.CLOUD, g, 0.4, 18, 0.3);
                Fx.sound(c.w(), g, SoundEvents.ENTITY_GENERIC_EXPLODE, 0.6f, 1.5f);
                var ring = Vfx.sprite(c.w(), g, Vfx.Sprite.RING, blade.color, net.minecraft.entity.decoration.DisplayEntity.BillboardMode.FIXED, 0.4f, 10);
                Vfx.next(null, () -> Vfx.scaleTo(ring, (float) (r * 2.2), 7));
                for (LivingEntity e : Targets.around(c, target.getBoundingBox().getCenter(), r)) {
                    if (e == target) continue;
                    Targets.hit(c, e, 2.5f + 2f * lvl);
                    Targets.knockFrom(e, target.getEntityPos(), 0.6 + lvl * 0.25, 0.35);
                }
                Targets.knockFrom(target, p.getEntityPos(), 0.4 + lvl * 0.2, 0.25);
            }
        }
    }

    public static void forget(ServerPlayerEntity p) {
        AFTERSHOCK_READY.remove(p.getUuid());
        SWING_SIDE.remove(p.getUuid());
    }
}
