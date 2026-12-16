package dev.greatblades.ability;

import dev.greatblades.Config;
import dev.greatblades.item.BladeItem;
import dev.greatblades.item.BladeTier;
import dev.greatblades.item.ModEnchants;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

/** Everything a move needs: who, where, which blade, and how strong it is with its enchantments. */
public record Ctx(ServerPlayerEntity p, ServerWorld w, ItemStack stack, BladeItem blade,
                  int titan, int rending, int tempest, int aftershock, int mastery) {

    public static Ctx of(ServerPlayerEntity p, ItemStack stack, BladeItem blade) {
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        return new Ctx(p, w, stack, blade,
                ModEnchants.level(w, stack, ModEnchants.TITANS_EDGE),
                ModEnchants.level(w, stack, ModEnchants.RENDING),
                ModEnchants.level(w, stack, ModEnchants.TEMPEST),
                ModEnchants.level(w, stack, ModEnchants.AFTERSHOCK),
                Mastery.level(p, blade.kind));
    }

    /** Damage multiplier for moves: blade tier, Titan's Edge (+20% per level) and the setting. */
    public float power() {
        double twins = blade.isTwin() ? 1.2 : 1.0;
        return (float) (blade.tier.power * twins * (1.0 + 0.2 * titan) * (1.0 + 0.05 * mastery) * Config.get().damageMultiplier);
    }

    /** Size multiplier: a bit from the tier, more from Rending. */
    public double size() {
        double tierSize = switch (blade.tier) {
            case IRON -> 1.0;
            case DIAMOND -> 1.1;
            case NETHERITE -> 1.2;
            case LEGENDARY -> 1.35;
        };
        return tierSize * (1.0 + 0.2 * rending);
    }

    /** Hardest block the cuts can break. */
    public float cutHardness() {
        return blade.tier.cutHardness + 1.5f * rending;
    }

    /** Range multiplier for flying slashes (Tempest). */
    public double reach() {
        return 1.0 + 0.25 * tempest;
    }

    public int color() {
        return blade.color;
    }

    public int accent() {
        return blade.accent;
    }

    public boolean legendary() {
        return blade.tier == BladeTier.LEGENDARY;
    }

    public Vec3d eye() {
        return p.getEyePos();
    }

    public Vec3d look() {
        return p.getRotationVector();
    }

    public Vec3d feet() {
        return p.getEntityPos();
    }

    /** Horizontal look direction (length 1). */
    public Vec3d flatLook() {
        Vec3d l = look();
        Vec3d f = new Vec3d(l.x, 0, l.z);
        if (f.lengthSquared() < 1e-6) {
            double yaw = Math.toRadians(p.getYaw());
            f = new Vec3d(-Math.sin(yaw), 0, Math.cos(yaw));
        }
        return f.normalize();
    }
}
