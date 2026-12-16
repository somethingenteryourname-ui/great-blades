package dev.greatblades.ability;

import dev.greatblades.fx.Vfx;
import dev.greatblades.item.Anim;
import dev.greatblades.util.Carver;
import dev.greatblades.util.Fx;
import dev.greatblades.util.Scheduler;
import dev.greatblades.util.Targets;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The three Twin Katana moves: Cross Fang (R), Whirlwind (G), Petal Storm (H). */
public final class DualMoves {

    private DualMoves() {
    }

    // ================================================================== R: Cross Fang

    /** Both blades raised crossed, then slashed outward: two crescents fly forward as one X. */
    public static void crossFang(Ctx c) {
        Moves.anim(c, Anim.DUAL_CROSS);
        Fx.sound(c.w(), c.eye(), SoundEvents.BLOCK_CHAIN_PLACE, 1.0f, 1.7f);
        Scheduler.later(c.p(), 6, () -> {
            double size = c.size();
            Fx.sound(c.w(), c.eye(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.3f, 1.2f);
            Fx.sound(c.w(), c.eye(), SoundEvents.ITEM_TRIDENT_RIPTIDE_1, 0.8f, 1.5f);
            Moves.kick(c.p(), 0.8f, 5, 1.2f);
            for (int side = -1; side <= 1; side += 2) {
                Slash.fly(c)
                        .width(5.6 * size)
                        .speed(1.6 * c.reach())
                        .life((int) (16 * c.reach()))
                        .damage(8.5f * c.power())
                        .thickness(0)
                        .knockback(0.4)
                        .roll(Math.toRadians(48) * side)
                        .launch();
            }
            Slash.flash(c, Vfx.Sprite.XSLASH, c.eye().add(0, -0.3, 0).add(c.look().multiply(2.6)), c.p().getYaw() + 180f, 0, 0,
                    (float) (3.2 * size), c.accent(), 1, 1, 3);
        });
    }

    // ================================================================== G: Whirlwind

    /** Arms out, you spin through the battlefield: a ring of blades cuts everything around you and pulls enemies in. */
    public static void whirlwind(Ctx c) {
        Moves.anim(c, Anim.DUAL_SPIN);
        double size = c.size();
        double radius = 3.8 * size;
        int duration = 30;
        Carver carver = new Carver(c);
        Vec3d dir = c.flatLook();
        Fx.sound(c.w(), c.eye(), SoundEvents.ENTITY_BREEZE_WIND_BURST, 1.0f, 1.3f);

        Scheduler.repeat(c.p(), duration, age -> {
            // drift forward while spinning
            Vec3d v = c.p().getVelocity();
            Targets.setVel(c.p(), new Vec3d(dir.x * 0.32, Math.min(v.y, 0.1), dir.z * 0.32));
            c.p().fallDistance = 0;
            Vec3d center = c.p().getEntityPos().add(0, 1.0, 0);
            float spin = age * 44f;
            // two blades sweep around you
            for (int k = 0; k < 2; k++) {
                float yaw = c.p().getYaw() + spin + k * 180f;
                Vec3d[] b = Slash.basis(yaw, 0, 0);
                Vec3d at = center.add(b[0].multiply(radius * 0.45));
                if (age % 2 == 0) {
                    Slash.flash(c, Vfx.Sprite.SLASH, at, yaw, 0, Math.toRadians(Fx.rand(-15, 15)), (float) (radius * 1.25),
                            k == 0 ? c.color() : c.accent(), 1, 0, 2);
                }
                Fx.arc(c.w(), Fx.dust(k == 0 ? c.color() : c.accent(), 1.1f), at.add(b[0].multiply(radius * 0.45)), b, radius * 0.9, 0.7, 6, 0.05);
                // cut a ring through the blocks at chest height
                for (double s = -1; s <= 1; s += 0.5) {
                    Vec3d q = center.add(b[0].multiply(radius * 0.9)).add(b[1].multiply(s * radius * 0.4)).add(0, Fx.rand(-0.4, 0.6), 0);
                    BlockPos bp = BlockPos.ofFloored(q);
                    if (bp.getY() >= BlockPos.ofFloored(c.feet().add(0, 0.2, 0)).getY()) carver.cut(bp, 0.05, b[0].multiply(0.3));
                }
            }
            Fx.p(c.w(), ParticleTypes.CLOUD, center.add(0, -0.8, 0), 3, radius * 0.4, 0.05, radius * 0.4, 0.02);
            if (age % 3 == 0) Fx.sound(c.w(), center, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 0.8f, 1.2f + (age % 9) * 0.05f);
            if (age % 3 == 0) {
                for (LivingEntity e : Targets.around(c, center, radius + 0.5)) {
                    Targets.hit(c, e, 3.6f * c.power());
                    Vec3d pull = center.subtract(e.getEntityPos()).multiply(0.12);
                    Targets.setVel(e, new Vec3d(pull.x + dir.x * 0.3, 0.15, pull.z + dir.z * 0.3));
                    Fx.p(c.w(), ParticleTypes.CRIT, e.getBoundingBox().getCenter(), 6, 0.3, 0.3);
                }
            }
            if (age == duration - 1) {
                Fx.sound(c.w(), center, SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1.2f, 0.9f);
                Fx.ringOut(c.w(), Fx.dust(c.color(), 1.5f), center.add(0, -0.7, 0), 0.6, 36, 0.5);
                for (LivingEntity e : Targets.around(c, center, radius + 1.5)) {
                    Targets.hit(c, e, 8f * c.power());
                    Targets.knockFrom(e, center, 1.1, 0.5);
                }
            }
        });
    }

    // ================================================================== H: Petal Storm

    /** Flash from enemy to enemy, slicing each one, then both blades cross in a final giant X. */
    public static void petalStorm(Ctx c) {
        Moves.anim(c, Anim.DUAL_CHAIN);
        double range = 14 * c.size();
        Vec3d eye = c.eye();
        Vec3d look = c.look();
        List<LivingEntity> targets = new ArrayList<>(Targets.inBox(c, new Box(eye, eye).expand(range)));
        targets.removeIf(e -> {
            Vec3d to = e.getBoundingBox().getCenter().subtract(eye);
            return to.length() > range || to.normalize().dotProduct(look) < 0.2;
        });
        targets.sort(Comparator.comparingDouble(e -> e.squaredDistanceTo(c.p())));
        if (targets.size() > 7) targets = new ArrayList<>(targets.subList(0, 7));
        final List<LivingEntity> chain = targets;
        Fx.sound(c.w(), eye, SoundEvents.ENTITY_EVOKER_PREPARE_ATTACK, 0.9f, 1.8f);
        int steps = Math.max(3, chain.size());
        Set<Integer> sliced = new HashSet<>();

        for (int i = 0; i < steps; i++) {
            final int n = i;
            Scheduler.later(c.p(), 3 + i * 4, () -> {
                Vec3d from = c.p().getEntityPos();
                Vec3d to;
                LivingEntity e = n < chain.size() ? chain.get(n) : null;
                if (e != null && e.isAlive()) {
                    // land just past the enemy, facing on
                    Vec3d through = e.getEntityPos().subtract(from);
                    Vec3d flat = new Vec3d(through.x, 0, through.z);
                    flat = flat.lengthSquared() < 1e-4 ? c.flatLook() : flat.normalize();
                    to = e.getEntityPos().add(flat.multiply(e.getWidth() * 0.5 + 1.2));
                } else {
                    to = from.add(c.flatLook().multiply(4.0));
                }
                if (!c.w().isSpaceEmpty(c.p(), c.p().getBoundingBox().offset(to.subtract(from)).contract(0.02))) {
                    Vec3d up = to.add(0, 1, 0);
                    if (c.w().isSpaceEmpty(c.p(), c.p().getBoundingBox().offset(up.subtract(from)).contract(0.02))) to = up;
                    else to = from;
                }
                Vec3d a = from.add(0, 1.0, 0), b = to.add(0, 1.0, 0);
                Fx.line(c.w(), Fx.dust(c.color(), 1.3f), a, b, 0.3, 1, 0.15);
                Fx.line(c.w(), Fx.dust(0xFFC0E6, 0.9f), a, b, 0.5, 2, 0.5);   // petals
                Fx.line(c.w(), ParticleTypes.END_ROD, a, b, 1.0, 1, 0.1);
                Targets.setVel(c.p(), Vec3d.ZERO);
                c.p().teleport(c.w(), to.x, to.y, to.z, java.util.Set.of(), c.p().getYaw(), c.p().getPitch(), false);
                c.p().fallDistance = 0;
                Fx.sound(c.w(), to, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.0f, 1.4f + n * 0.08f);
                if (e != null && e.isAlive() && sliced.add(e.getId())) {
                    Vec3d at = e.getBoundingBox().getCenter();
                    float yaw = (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
                    Slash.flash(c, Vfx.Sprite.XSLASH, at, yaw + 180f, 0, Math.toRadians(90), (float) Math.max(2.4, e.getHeight() * 1.5),
                            n % 2 == 0 ? c.color() : c.accent(), 1, 2, 3);
                    Targets.hit(c, e, 11f * c.power());
                    Fx.p(c.w(), ParticleTypes.CRIT, at, 18, 0.4, 0.4);
                    Fx.p(c.w(), Fx.dust(0xFFC0E6, 1.0f), at, 16, 0.6, 0.08);
                }
            });
        }
        Scheduler.later(c.p(), 3 + steps * 4 + 4, () -> {
            Vec3d center = c.p().getEntityPos().add(0, 1.0, 0);
            float yaw = c.p().getYaw();
            Fx.sound(c.w(), center, SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1.4f, 0.7f);
            Fx.sound(c.w(), center, SoundEvents.BLOCK_CHAIN_PLACE, 1.4f, 0.6f);
            Fx.shake(c.w(), center, 1.8f, 30);
            Slash.flash(c, Vfx.Sprite.XSLASH, center.add(c.flatLook().multiply(2.5)), yaw + 180f, 0, 0, (float) (6.5 * c.size()), c.color(), 2, 4, 5);
            Fx.p(c.w(), Fx.dust(0xFFC0E6, 1.2f), center, 60, 3.0, 0.1);
            for (LivingEntity e : Targets.around(c, center, 6.0 * c.size())) {
                Targets.hit(c, e, 9f * c.power());
                Targets.knockFrom(e, center, 0.9, 0.5);
            }
        });
    }
}
