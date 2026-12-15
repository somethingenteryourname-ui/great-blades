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
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;

/** The three greatsword moves: Crescent Wave (R), Ground Cleave (G), Titan Quake (H). */
public final class GreatswordMoves {

    private GreatswordMoves() {
    }

    // ================================================================== R: Crescent Wave

    /** Wind up to the side, then one huge horizontal swing that sends a giant crescent flying forward. */
    public static void crescentWave(Ctx c) {
        Moves.anim(c, Anim.GS_WIDE);
        Vec3d at = c.eye();
        Fx.sound(c.w(), at, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.0f, 0.5f);
        // the wind-up: energy gathers along the blade
        Scheduler.repeat(c.p(), 6, age -> {
            Vec3d side = Slash.basis(c.p().getYaw(), 0, 0)[1];
            Vec3d hand = c.p().getEntityPos().add(0, 1.3, 0).add(side.multiply(0.8)).add(c.flatLook().multiply(-0.3));
            Fx.p(c.w(), Fx.dust(c.color(), 1.0f), hand, 4, 0.25, 0.02);
            Fx.p(c.w(), ParticleTypes.ELECTRIC_SPARK, hand, 2, 0.2, 0.05);
        });
        Scheduler.later(c.p(), 6, () -> {
            double size = c.size();
            Fx.sound(c.w(), c.eye(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.5f, 0.6f);
            Fx.sound(c.w(), c.eye(), SoundEvents.ITEM_TRIDENT_RIPTIDE_1, 1.0f, 0.7f);
            Fx.sound(c.w(), c.eye(), SoundEvents.ENTITY_BREEZE_WIND_BURST, 0.9f, 0.6f);
            Moves.kick(c.p(), 1.2f, 6, 2.5f);
            // a big swing arc right at the blade, then the flying crescent
            Slash.flash(c, Vfx.Sprite.SLASH, c.eye().add(0, -0.4, 0).add(c.look().multiply(0.6)), c.p().getYaw(), c.p().getPitch() * 0.5f,
                    0, (float) (4.5 * size), c.accent(), 1, 1, 3);
            Slash.fly(c)
                    .width(7.0 * size)
                    .speed(1.15 * c.reach())
                    .life((int) (18 * c.reach()))
                    .damage(11f * c.power())
                    .thickness(1)
                    .knockback(0.9)
                    .launch();
        });
    }

    // ================================================================== G: Ground Cleave

    /** Raise the greatsword high, slam it down: a fissure tears through the ground in front of you. */
    public static void groundCleave(Ctx c) {
        Moves.anim(c, Anim.GS_OVERHEAD);
        c.p().addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 10, 3, false, false));
        Fx.sound(c.w(), c.eye(), SoundEvents.ENTITY_IRON_GOLEM_ATTACK, 1.0f, 0.6f);
        // wind-up glow above the head
        Scheduler.repeat(c.p(), 9, age -> {
            Vec3d top = c.p().getEntityPos().add(0, 2.6, 0).add(c.flatLook().multiply(-0.2));
            Fx.p(c.w(), Fx.dust(c.color(), 1.4f), top, 5, 0.3, 0.03);
            Fx.p(c.w(), ParticleTypes.END_ROD, top, 1, 0.2, 0.02);
        });
        Scheduler.later(c.p(), 9, () -> {
            Vec3d dir = c.flatLook();
            Vec3d start = c.feet().add(dir.multiply(1.6));
            Vec3d g0 = Targets.ground(c.w(), start, 2, 4);
            if (g0 == null) g0 = start;
            final Vec3d ground = g0;
            double size = c.size();
            int length = (int) Math.round(15 * size);
            int depth = 2 + c.rending() + (c.legendary() ? 1 : 0);
            float damage = 14f * c.power();

            Fx.sound(c.w(), ground, SoundEvents.ITEM_MACE_SMASH_GROUND_HEAVY, 1.6f, 0.7f);
            Fx.sound(c.w(), ground, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.2f, 0.7f);
            Fx.shake(c.w(), ground, 2.6f, 30);
            Moves.kick(c.p(), 2.0f, 8, -6f);
            Fx.p(c.w(), ParticleTypes.EXPLOSION, ground.add(dir.multiply(1.5)).add(0, 0.3, 0), 2, 0.3, 0);
            Fx.ringOut(c.w(), ParticleTypes.CLOUD, ground.add(0, 0.15, 0), 0.6, 26, 0.35);
            Fx.ringOut(c.w(), Fx.dust(c.color(), 1.6f), ground.add(0, 0.2, 0), 0.6, 30, 0.45);
            Slash.flash(c, Vfx.Sprite.SLASH, ground.add(0, 1.1, 0).add(dir.multiply(1.6)), c.p().getYaw(), 0f,
                    Math.PI / 2, (float) (3.4 * size), c.accent(), 1, 1, 3);

            Carver carver = new Carver(c);
            Set<Integer> hitIds = new HashSet<>();
            Vec3d side = new Vec3d(-dir.z, 0, dir.x);
            float yaw = c.p().getYaw();

            Scheduler.repeat(null, length, step -> {
                Vec3d along = ground.add(dir.multiply(step * 1.0));
                Vec3d g = Targets.ground(c.w(), along.add(0, 1, 0), 3, 5);
                if (g == null) g = along;
                // the crack: center goes deep, the sides less
                double widen = 1.0 + 0.7 * Math.sin(Math.PI * step / (double) length);
                for (int w = -1; w <= 1; w++) {
                    int d = w == 0 ? depth : Math.max(1, depth - 1);
                    if (w != 0 && widen < 1.3 && step % 2 == 1) d = Math.max(1, d - 1);
                    for (int y = 1; y <= d; y++) {
                        BlockPos bp = BlockPos.ofFloored(g.add(side.multiply(w * 0.95)).add(0, -y + 0.5, 0));
                        carver.cut(bp, y == 1 ? 0.45 : 0.15, side.multiply(w * 0.3 + Fx.rand(-0.15, 0.15)).add(0, 0.25, 0));
                    }
                    // plants and snow on top get cut too
                    BlockPos top = BlockPos.ofFloored(g.add(side.multiply(w * 0.95)).add(0, 0.5, 0));
                    BlockState topState = c.w().getBlockState(top);
                    if (!topState.isAir() && topState.getCollisionShape(c.w(), top).isEmpty()) carver.cut(top);
                }
                // glowing crack decal, spikes of light, dust
                if (step % 2 == 0) {
                    DisplayEntity.ItemDisplayEntity crack = Vfx.sprite(c.w(), g.add(0, 0.06, 0), Vfx.Sprite.CRACK, c.color(),
                            DisplayEntity.BillboardMode.FIXED, 0.01f, 46);
                    Quaternionf rot = new Quaternionf().rotationY((float) (Math.PI - Math.toRadians(yaw)) + (float) Fx.rand(-0.25, 0.25));
                    Vfx.set(crack, new Vector3f(), rot, new Vector3f(0.4f, 1f, 0.4f), 0);
                    Vfx.next(null, () -> Vfx.set(crack, new Vector3f(), rot, new Vector3f(3.2f, 1f, 3.2f), 3));
                    Scheduler.later(null, 34, () -> Vfx.set(crack, new Vector3f(), rot, new Vector3f(2.4f, 1f, 0.02f), 10));
                }
                Fx.p(c.w(), Fx.dust(c.color(), 1.8f), g.add(0, 0.4, 0), 10, 0.5, 0.4, 0.5, 0.02);
                Fx.p(c.w(), ParticleTypes.LARGE_SMOKE, g.add(0, 0.3, 0), 3, 0.4, 0.05);
                Fx.p(c.w(), ParticleTypes.ELECTRIC_SPARK, g.add(0, 0.5, 0), 6, 0.4, 0.2);
                BlockState under = c.w().getBlockState(BlockPos.ofFloored(g.add(0, -0.5, 0)));
                if (!under.isAir()) Fx.p(c.w(), Fx.block(under), g.add(0, 0.6, 0), 14, 0.6, 0.3, 0.6, 0.2);
                if (step % 3 == 0) Fx.sound(c.w(), g, SoundEvents.BLOCK_DEEPSLATE_BREAK, 1.2f, 0.6f);

                // enemies standing on the fissure get hit and launched
                for (LivingEntity e : Targets.around(c, g.add(0, 1, 0), 2.4)) {
                    if (!hitIds.add(e.getId())) continue;
                    Targets.hit(c, e, damage);
                    Targets.setVel(e, new Vec3d(dir.x * 0.3, 0.95, dir.z * 0.3));
                    Fx.p(c.w(), ParticleTypes.CRIT, e.getBoundingBox().getCenter(), 16, 0.4, 0.4);
                }
                if (step == length - 1) {
                    Fx.p(c.w(), ParticleTypes.EXPLOSION, g.add(0, 0.5, 0), 3, 0.6, 0);
                    Fx.sound(c.w(), g, SoundEvents.ENTITY_GENERIC_EXPLODE, 0.9f, 0.9f);
                }
            });
        });
    }

    // ================================================================== H: Titan Quake

    /** Leap into the air with the blade raised, then slam down: a shockwave rips up the ground all around. */
    public static void titanQuake(Ctx c) {
        Moves.anim(c, Anim.GS_LEAP);
        Vec3d dir = c.flatLook();
        Targets.setVel(c.p(), new Vec3d(dir.x * 0.45, 1.15, dir.z * 0.45));
        c.p().fallDistance = 0;
        Fx.sound(c.w(), c.feet(), SoundEvents.ENTITY_BREEZE_WIND_BURST, 1.2f, 0.8f);
        Fx.ringOut(c.w(), ParticleTypes.CLOUD, c.feet().add(0, 0.1, 0), 0.4, 20, 0.25);
        boolean[] slammed = {false};
        boolean[] diving = {false};

        Scheduler.run(c.p(), age -> {
            c.p().fallDistance = 0;
            Vec3d body = c.p().getEntityPos().add(0, 1.0, 0);
            Fx.p(c.w(), Fx.dust(c.color(), 1.3f), body, 4, 0.4, 0.6, 0.4, 0.02);
            if (age == 9 && !diving[0]) {
                diving[0] = true;
                Targets.setVel(c.p(), new Vec3d(dir.x * 0.2, -2.4, dir.z * 0.2));
                Fx.sound(c.w(), body, SoundEvents.ITEM_TRIDENT_RIPTIDE_1, 1.0f, 0.6f);
            }
            if (diving[0]) {
                Fx.line(c.w(), Fx.dust(c.accent(), 1.0f), body, body.add(0, 1.6, 0), 0.4, 1, 0.1);
            }
            boolean landed = age > 4 && (c.p().isOnGround() || c.p().isTouchingWater());
            if ((landed && diving[0]) || age >= 40) {
                slammed[0] = true;
                impact(c);
                return true;
            }
            return false;
        });
    }

    private static void impact(Ctx c) {
        c.p().fallDistance = 0;
        Vec3d center0 = Targets.ground(c.w(), c.feet().add(0, 0.5, 0), 1, 3);
        final Vec3d center = center0 == null ? c.feet() : center0;
        double size = c.size();
        double radius = 7.5 * size;
        float damage = 18f * c.power();
        int rings = (int) Math.ceil(radius);

        Fx.sound(c.w(), center, SoundEvents.ENTITY_GENERIC_EXPLODE, 2.0f, 0.55f);
        Fx.sound(c.w(), center, SoundEvents.ITEM_MACE_SMASH_GROUND_HEAVY, 2.0f, 0.5f);
        Fx.sound(c.w(), center, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 0.8f, 0.7f);
        Fx.shake(c.w(), center, 4.0f, 48);
        Moves.kick(c.p(), 3.0f, 12, -8f);
        Fx.p(c.w(), ParticleTypes.EXPLOSION_EMITTER, center.add(0, 0.5, 0), 1, 0, 0);
        Fx.p(c.w(), Fx.dust(c.color(), 2.5f), center.add(0, 0.5, 0), 60, 1.2, 0.5, 1.2, 0.1);

        DisplayEntity.ItemDisplayEntity flare = Vfx.glow(c.w(), center.add(0, 1.0, 0), Vfx.Sprite.FLARE, c.color(), 0.5f, 16);
        Vfx.pulse(c.p(), flare, (float) (6 * size), 3, 4, 8);
        DisplayEntity.ItemDisplayEntity ring = Vfx.sprite(c.w(), center.add(0, 0.12, 0), Vfx.Sprite.RING, c.color(),
                DisplayEntity.BillboardMode.FIXED, 0.5f, 22);
        Vfx.next(null, () -> Vfx.scaleTo(ring, (float) (radius * 2.3), 12));
        Scheduler.later(null, 14, () -> Vfx.scaleTo(ring, (float) (radius * 2.6), 7));
        Scheduler.later(null, 17, () -> Vfx.kill(ring));
        // radial cracks
        for (int i = 0; i < 8; i++) {
            float ang = (float) (i * Math.PI / 4 + Fx.rand(-0.2, 0.2));
            Vec3d dir = new Vec3d(Math.sin(ang), 0, Math.cos(ang));
            Vec3d at = center.add(dir.multiply(radius * 0.45)).add(0, 0.07, 0);
            DisplayEntity.ItemDisplayEntity crack = Vfx.sprite(c.w(), at, Vfx.Sprite.CRACK, c.color(), DisplayEntity.BillboardMode.FIXED, 0.01f, 70);
            Quaternionf rot = new Quaternionf().rotationY(ang);
            Vfx.set(crack, new Vector3f(), rot, new Vector3f(0.3f, 1f, 0.3f), 0);
            Vfx.next(null, () -> Vfx.set(crack, new Vector3f(), rot, new Vector3f((float) (radius * 0.55), 1f, (float) (radius * 0.95)), 5));
            Scheduler.later(null, 56, () -> Vfx.set(crack, new Vector3f(), rot, new Vector3f((float) (radius * 0.4), 1f, 0.02f), 12));
        }

        Carver carver = new Carver(c);
        Set<Integer> hitIds = new HashSet<>();
        Scheduler.repeat(null, rings, step -> {
            double r = step + 1.5;
            int points = (int) Math.max(10, r * 7);
            for (int i = 0; i < points; i++) {
                double a = i * Math.PI * 2 / points + Fx.rand(-0.05, 0.05);
                Vec3d out = new Vec3d(Math.cos(a), 0, Math.sin(a));
                Vec3d at = center.add(out.multiply(r));
                Vec3d g = Targets.ground(c.w(), at.add(0, 1.5, 0), 2, 4);
                if (g == null) continue;
                // the ground gets ripped up: deep near the middle, shallow at the edge
                int depth = r < radius * 0.5 ? 2 : 1;
                if (step % 2 == 1 && r > radius * 0.75 && Fx.random().nextBoolean()) depth = 0;
                for (int y = 1; y <= depth; y++) {
                    carver.cut(BlockPos.ofFloored(g.add(0, -y + 0.5, 0)), y == 1 ? 0.32 : 0.1, out.multiply(0.35).add(0, 0.35, 0));
                }
                BlockPos top = BlockPos.ofFloored(g.add(0, 0.5, 0));
                BlockState topState = c.w().getBlockState(top);
                if (!topState.isAir() && topState.getCollisionShape(c.w(), top).isEmpty()) carver.cut(top);
                if (i % 2 == 0) {
                    BlockState under = c.w().getBlockState(BlockPos.ofFloored(g.add(0, -0.5, 0)));
                    if (!under.isAir()) Fx.vel(c.w(), Fx.block(under), g.add(0, 0.3, 0), out.add(0, 1.2, 0), 0.4);
                    Fx.vel(c.w(), ParticleTypes.CLOUD, g.add(0, 0.2, 0), out.add(0, 0.15, 0), 0.4);
                }
                if (i % 3 == 0) Fx.p(c.w(), Fx.dust(c.color(), 1.7f), g.add(0, 0.4, 0), 1, 0.1, 0);
            }
            // the wave hits everything it reaches
            for (LivingEntity e : Targets.around(c, center.add(0, 1, 0), r + 1.2)) {
                if (!hitIds.add(e.getId())) continue;
                double d = e.getEntityPos().distanceTo(center);
                float falloff = (float) Math.max(0.5, 1.0 - d / (radius + 2) * 0.5);
                Targets.hit(c, e, damage * falloff);
                Targets.knockFrom(e, center, 1.3 * falloff + 0.4, 0.9);
                Fx.p(c.w(), ParticleTypes.CRIT, e.getBoundingBox().getCenter(), 18, 0.4, 0.4);
            }
            if (step % 2 == 0) Fx.sound(c.w(), center, SoundEvents.BLOCK_DEEPSLATE_BREAK, 1.6f, 0.5f + step * 0.04f);
        });
    }
}
