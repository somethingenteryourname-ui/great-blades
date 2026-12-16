package dev.greatblades.ability;

import dev.greatblades.Config;
import dev.greatblades.item.Anim;
import dev.greatblades.item.BladeItem;
import dev.greatblades.item.BladeKind;
import dev.greatblades.net.AnimS2C;
import dev.greatblades.net.CooldownS2C;
import dev.greatblades.net.ShakeS2C;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Uses a move (R = 0, G = 1, H = 2) with the blade in the player's main hand, and tracks the cooldowns. */
public final class Moves {

    private static final Map<UUID, long[]> READY_AT = new HashMap<>();
    private static final Set<UUID> NO_COOLDOWN = new HashSet<>();
    private static long now;

    private Moves() {
    }

    public static void tick() {
        now++;
    }

    public static long now() {
        return now;
    }

    public static boolean toggleNoCooldown(ServerPlayerEntity p) {
        if (!NO_COOLDOWN.remove(p.getUuid())) {
            NO_COOLDOWN.add(p.getUuid());
            READY_AT.remove(p.getUuid());
            for (int i = 0; i < 3; i++) sendCooldown(p, i, 0, 1);
            return true;
        }
        return false;
    }

    public static void use(ServerPlayerEntity p, int slot) {
        if (slot < 0 || slot > 2 || !p.isAlive() || p.isSpectator()) return;
        ItemStack stack = p.getMainHandStack();
        if (!(stack.getItem() instanceof BladeItem blade)) return;
        long[] ready = READY_AT.computeIfAbsent(p.getUuid(), u -> new long[3]);
        if (ready[slot] > now) {
            double secs = (ready[slot] - now) / 20.0;
            p.sendMessage(Text.literal(blade.kind.moves[slot] + " recharging: " + String.format("%.1fs", secs)).formatted(Formatting.GRAY), true);
            return;
        }
        Ctx c = Ctx.of(p, stack, blade);
        if (blade.kind == BladeKind.GREATSWORD) {
            switch (slot) {
                case 0 -> GreatswordMoves.crescentWave(c);
                case 1 -> GreatswordMoves.groundCleave(c);
                default -> GreatswordMoves.titanQuake(c);
            }
        } else if (blade.kind == BladeKind.DUAL) {
            switch (slot) {
                case 0 -> DualMoves.crossFang(c);
                case 1 -> DualMoves.whirlwind(c);
                default -> DualMoves.petalStorm(c);
            }
        } else {
            switch (slot) {
                case 0 -> KatanaMoves.windCutter(c);
                case 1 -> KatanaMoves.flashStep(c);
                default -> KatanaMoves.thousandCuts(c);
            }
        }
        if (!NO_COOLDOWN.contains(p.getUuid())) {
            double cd = blade.kind.cooldowns[slot] * blade.tier.cooldownFactor * (1.0 - 0.12 * c.tempest()) * (1.0 - 0.025 * c.mastery()) * Config.get().cooldownMultiplier;
            int ticks = Math.max(5, (int) Math.round(cd));
            ready[slot] = now + ticks;
            sendCooldown(p, slot, ticks, ticks);
        }
        Mastery.add(p, blade.kind, 4);
        // moves wear the blade a little (not in creative)
        if (!p.isCreative()) stack.damage(slot == 2 ? 6 : 3, p, net.minecraft.entity.EquipmentSlot.MAINHAND);
    }

    public static void sendCooldown(ServerPlayerEntity p, int slot, int ticks, int total) {
        if (ServerPlayNetworking.canSend(p, CooldownS2C.ID)) ServerPlayNetworking.send(p, new CooldownS2C(slot, ticks, total));
    }

    /** Plays a body animation on everyone's screen (including the player's own first person view). */
    public static void anim(Ctx c, Anim anim) {
        anim(c.w(), c.p(), anim);
    }

    public static void anim(ServerWorld w, ServerPlayerEntity who, Anim anim) {
        AnimS2C packet = new AnimS2C(who.getId(), anim.ordinal());
        for (ServerPlayerEntity pl : w.getPlayers()) {
            if (pl != who && pl.getEntityPos().squaredDistanceTo(who.getEntityPos()) > 128 * 128) continue;
            if (ServerPlayNetworking.canSend(pl, AnimS2C.ID)) ServerPlayNetworking.send(pl, packet);
        }
    }

    /** Camera kick for the user only: a short shake plus a pitch dip (negative) or lift (positive). */
    public static void kick(ServerPlayerEntity p, float shake, int ticks, float pitch) {
        if (ServerPlayNetworking.canSend(p, ShakeS2C.ID)) ServerPlayNetworking.send(p, new ShakeS2C(shake, ticks, pitch));
    }

    public static void forget(ServerPlayerEntity p) {
        READY_AT.remove(p.getUuid());
    }

    public static void clear() {
        READY_AT.clear();
    }
}
