package dev.greatblades.ability;

import dev.greatblades.fx.Vfx;
import dev.greatblades.item.Anim;
import dev.greatblades.util.Carver;
import dev.greatblades.util.Fx;
import dev.greatblades.util.Scheduler;
import dev.greatblades.util.Targets;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The three katana moves: Wind Cutter (R), Flash Step (G), Thousand Cuts (H). */
public final class KatanaMoves {

    private KatanaMoves() {
    }

    // ================================================================== R: Wind Cutter

    /** Three lightning-fast swings, each sending a thin crescent flying forward. */
    public static void windCutter(Ctx c) {
        Moves.anim(c, Anim.KT_TRIPLE);
        double[] rolls = {Math.toRadians(38), Math.toRadians(-38), 0};
        for (int i = 0; i < 3; i++) {
            final int n = i;
            Scheduler.later(c.p(), 1 + i * 5, () -> {
                Fx.sound(c.w(), c.eye(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.0f, 1.3f + n * 0.15f);
                Fx.sound(c.w(), c.eye(), SoundEvents.ITEM_TRIDENT_THROW, 0.7f, 1.6f);
                Moves.kick(c.p(), 0.5f, 3, n == 2 ? 1.5f : 0.6f);
                double size = c.size();
                Slash.fly(c)
                        .width((n == 2 ? 5.2 : 4.2) * size)
                        .speed(1.75 * c.reach())
                        .life((int) (14 * c.reach()))
                        .damage(7.5f * c.power())
                        .thickness(0)
                        .knockback(0.35)
                        .roll(rolls[n])
                        .launch();
            });
        }
    }

    // ================================================================== G: Flash Step

    /** Crouch into a draw stance, vanish forward through everything in your path, then they all get sliced. */
    public static void flashStep(Ctx c) {
        Moves.anim(c, Anim.KT_DASH);
        Fx.sound(c.w(), c.eye(), SoundEvents.BLOCK_CHAIN_PLACE, 1.0f, 1.8f);
        Scheduler.repeat(c.p(), 4, age -> Fx.p(c.w(), Fx.dust(c.color(), 0.9f), c.p().getEntityPos().add(0, 0.9, 0), 6, 0.35, 0.5, 0.35, 0.02));

        Scheduler.later(c.p(), 4, () -> {
            Vec3d look = c.look();
            float pitch = c.p().getPitch();
            // along the ground, unless you clearly look up or down
            Vec3d dir = Math.abs(pitch) < 35f ? c.flatLook()
                    : new Vec3d(look.x, Math.max(-0.5, Math.min(0.5, look.y)), look.z).normalize();
            double max = 12 * c.size() * c.reach();
            Vec3d from = c.feet().add(0, 0.05, 0);
            Vec3d to = from;
            double lift = 0;
            // walk the path until something solid is in the way (steps up one block like walking up a slope)
            for (double t = 0.5; t <= max; t += 0.5) {
                Vec3d next = from.add(dir.multiply(t)).add(0, lift, 0);
                Box b = c.p().getBoundingBox().offset(next.subtract(c.feet())).contract(0.02);
                if (!c.w().isSpaceEmpty(c.p(), b)) {
                    Vec3d up = next.add(0, 1.0, 0);
                    Box bu = c.p().getBoundingBox().offset(up.subtract(c.feet())).contract(0.02);
                    if (!c.w().isSpaceEmpty(c.p(), bu)) break;
                    lift += 1.0;
                    next = up;
                }
                to = next;
            }
            final Vec3d end = to;
            // who is in the path
            List<LivingEntity> victims = new ArrayList<>();
            Box sweep = new Box(from, end).expand(1.8, 1.4, 1.8);
            for (LivingEntity e : Targets.inBox(c, sweep)) {
                Vec3d p = e.getBoundingBox().getCenter();
                Vec3d seg = end.subtract(from);
                double len2 = seg.lengthSquared();
                double t = len2 < 1e-6 ? 0 : Math.max(0, Math.min(1, p.subtract(from).dotProduct(seg) / len2));
                Vec3d closest = from.add(seg.multiply(t)).add(0, 0.9, 0);
                if (closest.distanceTo(p) <= 2.0) victims.add(e);
            }

            // the dash: afterimage trail, then you are there
            Vec3d a = from.add(0, 0.9, 0), b2 = end.add(0, 0.9, 0);
            Fx.line(c.w(), Fx.dust(c.color(), 1.5f), a, b2, 0.25, 2, 0.15);
            Fx.line(c.w(), Fx.dust(0xFFFFFF, 0.8f), a, b2, 0.35, 1, 0.05);
            Fx.line(c.w(), ParticleTypes.END_ROD, a, b2, 0.8, 1, 0.1);
            Fx.line(c.w(), ParticleTypes.CLOUD, from.add(0, 0.2, 0), end.add(0, 0.2, 0), 0.6, 1, 0.15);
            Fx.sound(c.w(), from, SoundEvents.ITEM_TRIDENT_RIPTIDE_1, 1.0f, 1.6f);
            Fx.sound(c.w(), end, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.2f, 1.5f);
            Slash.flash(c, Vfx.Sprite.SLASH, a.lerp(b2, 0.5), c.p().getYaw(), 0, Math.toRadians(90), 2.2f, c.color(), 1, 2, 4);
            Targets.setVel(c.p(), Vec3d.ZERO);
            c.p().teleport(c.w(), end.x, end.y, end.z, java.util.Set.of(), c.p().getYaw(), c.p().getPitch(), false);
            c.p().fallDistance = 0;
            Moves.kick(c.p(), 0.8f, 5, 1.5f);

            // grass, flowers and leaves along the path get sliced
            Carver carver = new Carver(c, Math.min(c.cutHardness(), 0.6f));
            for (double t = 0; t <= from.distanceTo(end); t += 0.5) {
                Vec3d p = from.lerp(end, t / Math.max(0.5, from.distanceTo(end)));
                for (int y = 0; y <= 1; y++) {
                    BlockPos bp = BlockPos.ofFloored(p.add(0, y + 0.3, 0));
                    BlockState s = c.w().getBlockState(bp);
                    if (!s.isAir() && s.getCollisionShape(c.w(), bp).isEmpty()) carver.cut(bp);
                }
            }

            // the delayed cuts: sheathe... and they all fall apart
            for (LivingEntity e : victims) {
                e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 14, 5, false, false));
            }
            Scheduler.later(c.p(), 11, () -> {
                Fx.sound(c.w(), c.p().getEntityPos(), SoundEvents.BLOCK_CHAIN_PLACE, 1.2f, 0.9f);
                Fx.sound(c.w(), c.p().getEntityPos(), SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1.2f, 0.8f);
                float yaw = c.p().getYaw();
                for (LivingEntity e : victims) {
                    if (!e.isAlive()) continue;
                    Vec3d at = e.getBoundingBox().getCenter();
                    float w = (float) Math.max(2.2, e.getHeight() * 1.6);
                    Slash.flash(c, Vfx.Sprite.XSLASH, at, yaw + 180f, 0, Math.toRadians(90), w, c.color(), 1, 3, 4);
                    Targets.hit(c, e, 13f * c.power());
                    Fx.p(c.w(), ParticleTypes.SWEEP_ATTACK, at, 3, 0.4, 0);
                    Fx.p(c.w(), ParticleTypes.CRIT, at, 22, 0.5, 0.5);
                    Fx.p(c.w(), Fx.dust(c.accent(), 1.4f), at, 18, 0.5, 0.1);
                }
                if (!victims.isEmpty()) Fx.sound(c.w(), c.p().getEntityPos(), SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1.2f, 0.7f);
            });
        });
    }

    // ================================================================== H: Thousand Cuts

    /** Hover and unleash a storm of slashes around the target, then one giant X slash that dices everything. */
    public static void thousandCuts(Ctx c) {
        Moves.anim(c, Anim.KT_FLURRY);
        Vec3d aim = Targets.lookPoint(c, 14);
        Vec3d toAim = aim.subtract(c.eye());
        double dist = toAim.length();
        if (dist > 9) aim = c.eye().add(toAim.multiply(9 / dist));
        if (dist < 3.5) aim = c.eye().add(c.look().multiply(3.5));
        final Vec3d center = aim;
        double size = c.size();
        double radius = 4.2 * size;
        int duration = 30;
        Carver carver = new Carver(c);

        Fx.sound(c.w(), center, SoundEvents.ENTITY_EVOKER_PREPARE_ATTACK, 1.0f, 1.6f);
        Fx.sound(c.w(), c.eye(), SoundEvents.ITEM_TRIDENT_RIPTIDE_1, 0.8f, 1.8f);
        Targets.setVel(c.p(), new Vec3d(0, 0.35, 0));

        Scheduler.run(c.p(), age -> {
            // you float while the storm rages
            if (age < duration) {
                Vec3d v = c.p().getVelocity();
                Targets.setVel(c.p(), new Vec3d(v.x * 0.5, Math.max(v.y, -0.02) * 0.6, v.z * 0.5));
                c.p().fallDistance = 0;
            }
            if (age < duration) {
                Fx.p(c.w(), Fx.dust(c.color(), 1.2f), center, 6, radius * 0.4, 0.05);
                if (age % 3 == 0) Fx.p(c.w(), ParticleTypes.SWEEP_ATTACK, center, 2, radius * 0.4, 0);
                for (int k = 0; k < 2; k++) {
                    Vec3d at = center.add(Fx.rand(-1, 1) * radius * 0.6, Fx.rand(-0.6, 0.8) * radius * 0.5, Fx.rand(-1, 1) * radius * 0.6);
                    float yaw = (float) Fx.rand(0, 360);
                    float pitch = (float) Fx.rand(-50, 50);
                    double roll = Fx.rand(-Math.PI, Math.PI);
                    Slash.flash(c, Vfx.Sprite.SLASH, at, yaw, pitch, roll, (float) (Fx.rand(2.6, 4.2) * size),
                            k == 0 ? c.color() : c.accent(), 1, 1, 2);
                    // each slash cuts a thin line through the blocks it touches
                    Vec3d[] b = Slash.basis(yaw, pitch, roll);
                    for (double s = -1.6; s <= 1.6; s += 0.5) {
                        carver.cut(BlockPos.ofFloored(at.add(b[1].multiply(s * size))), 0.06, b[0].multiply(0.2));
                    }
                }
                if (age % 2 == 0) {
                    Fx.sound(c.w(), center, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 0.8f, (float) Fx.rand(1.2, 1.9));
                    for (LivingEntity e : Targets.around(c, center, radius + 0.8)) {
                        Targets.hit(c, e, 3.2f * c.power());
                        Vec3d pull = center.subtract(e.getEntityPos()).multiply(0.06);
                        Targets.setVel(e, new Vec3d(pull.x, 0.05, pull.z));
                        Fx.p(c.w(), ParticleTypes.CRIT, e.getBoundingBox().getCenter(), 6, 0.3, 0.3);
                    }
                }
                return false;
            }
            // the finale: one giant X
            Fx.sound(c.w(), center, SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1.6f, 0.6f);
            Fx.sound(c.w(), center, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.3f, 1.2f);
            Fx.sound(c.w(), center, SoundEvents.BLOCK_CHAIN_PLACE, 1.4f, 0.6f);
            Fx.shake(c.w(), center, 2.4f, 36);
            Moves.kick(c.p(), 1.6f, 8, 2f);
            float yaw = c.p().getYaw();
            Slash.flash(c, Vfx.Sprite.XSLASH, center, yaw + 180f, 0, 0, (float) (radius * 2.6), c.color(), 2, 5, 6);
            Slash.flash(c, Vfx.Sprite.SLASH, center, yaw, 0, Math.toRadians(45), (float) (radius * 2.2), c.accent(), 1, 3, 5);
            Slash.flash(c, Vfx.Sprite.SLASH, center, yaw, 0, Math.toRadians(-45), (float) (radius * 2.2), c.accent(), 1, 3, 5);
            Fx.p(c.w(), ParticleTypes.EXPLOSION, center, 4, radius * 0.3, 0);
            Fx.p(c.w(), Fx.dust(c.color(), 2.2f), center, 80, radius * 0.5, 0.15);
            Fx.p(c.w(), ParticleTypes.END_ROD, center, 30, radius * 0.4, 0.2);
            for (LivingEntity e : Targets.around(c, center, radius + 1.5)) {
                Targets.hit(c, e, 14f * c.power());
                Targets.knockFrom(e, center, 1.0, 0.6);
            }
            // everything cuttable in the storm gets diced
            int r = (int) Math.ceil(radius * 0.85);
            BlockPos cb = BlockPos.ofFloored(center);
            for (int dx = -r; dx <= r; dx++) {
                for (int dy = -r; dy <= r; dy++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (dx * dx + dy * dy + dz * dz > r * r) continue;
                        BlockPos bp = cb.add(dx, dy, dz);
                        if (bp.isWithinDistance(c.p().getBlockPos(), 1.9)) continue;
                        Vec3d outward = new Vec3d(dx, dy, dz).normalize().multiply(0.4);
                        carver.cut(bp, 0.08, outward);
                    }
                }
            }
            return true;
        });
    }
}
