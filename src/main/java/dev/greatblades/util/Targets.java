package dev.greatblades.util;

import dev.greatblades.ability.Ctx;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.Tameable;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.List;

/** Who the moves hit, and where the player is aiming. */
public final class Targets {

    private Targets() {
    }

    /** Anything a move may hit: not you, not your pets, not villagers/traders, not armor stands. */
    public static boolean isValid(LivingEntity e, ServerPlayerEntity p) {
        if (e == p || !e.isAlive() || e.isSpectator()) return false;
        if (e instanceof ArmorStandEntity) return false;
        if (e instanceof MerchantEntity) return false;
        if (e instanceof Tameable t && t.getOwner() == p) return false;
        return true;
    }

    public static List<LivingEntity> around(Ctx c, Vec3d center, double r) {
        return c.w().getEntitiesByClass(LivingEntity.class, Box.of(center, r * 2, r * 2, r * 2),
                e -> isValid(e, c.p()) && e.getBoundingBox().getCenter().squaredDistanceTo(center) <= r * r);
    }

    public static List<LivingEntity> inBox(Ctx c, Box box) {
        return c.w().getEntitiesByClass(LivingEntity.class, box, e -> isValid(e, c.p()));
    }

    public static BlockHitResult lookBlock(Ctx c, double range) {
        Vec3d eye = c.eye();
        Vec3d end = eye.add(c.look().multiply(range));
        return c.w().raycast(new RaycastContext(eye, end, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, c.p()));
    }

    /** Where the player aims: the block they look at, or max range. */
    public static Vec3d lookPoint(Ctx c, double range) {
        BlockHitResult b = lookBlock(c, range);
        if (b.getType() != HitResult.Type.MISS) return b.getPos();
        return c.eye().add(c.look().multiply(range));
    }

    /** Ground level near a point (scans up and down a bit), so effects sit on the floor. */
    public static Vec3d ground(ServerWorld w, Vec3d at, int up, int down) {
        BlockPos start = BlockPos.ofFloored(at);
        for (int dy = up; dy >= -down; dy--) {
            BlockPos pos = start.add(0, dy, 0);
            BlockState below = w.getBlockState(pos.down());
            if (w.getBlockState(pos).isAir() && !below.isAir() && below.getFluidState().isEmpty()) {
                return new Vec3d(at.x, pos.getY(), at.z);
            }
        }
        return null;
    }

    /** Move damage, credited to the player (so you get XP and loot). Ignores the hurt cooldown so fast cuts all land. */
    public static boolean hit(Ctx c, LivingEntity e, float amount) {
        if (!e.isAlive()) return false;
        e.timeUntilRegen = 0;
        boolean done = e.damage(c.w(), c.w().getDamageSources().playerAttack(c.p()), amount);
        if (c.legendary() && e.isAlive()) {
            if (c.blade().isGreatsword()) {
                e.setOnFireFor(4f);
            } else {
                e.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                        net.minecraft.entity.effect.StatusEffects.SLOWNESS, 40, 2, false, true));
            }
        }
        return done;
    }

    public static void push(Entity e, Vec3d v) {
        e.addVelocity(v.x, v.y, v.z);
        e.velocityDirty = true;
    }

    public static void setVel(Entity e, Vec3d v) {
        e.setVelocity(v);
        e.velocityDirty = true;
    }

    /** Push away from a point, with some lift. */
    public static void knockFrom(Entity e, Vec3d from, double strength, double lift) {
        Vec3d d = e.getEntityPos().subtract(from);
        d = new Vec3d(d.x, 0, d.z);
        if (d.lengthSquared() < 1e-4) d = new Vec3d(Fx.rand(-1, 1), 0, Fx.rand(-1, 1));
        push(e, d.normalize().multiply(strength).add(0, lift, 0));
    }
}
