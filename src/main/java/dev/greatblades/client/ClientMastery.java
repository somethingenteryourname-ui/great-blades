package dev.greatblades.client;

import dev.greatblades.item.BladeItem;
import dev.greatblades.item.BladeKind;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.HashMap;
import java.util.Map;

/** Every player's blade mastery as last sent by the server (it changes how their swings and moves look). */
public final class ClientMastery {

    private static final Map<Integer, int[]> LEVELS = new HashMap<>();
    private static final Map<Integer, int[]> PROGRESS = new HashMap<>();

    private ClientMastery() {
    }

    public static void set(int entityId, int levels, int progress) {
        int n = BladeKind.values().length;
        int[] l = new int[n], p = new int[n];
        for (int i = 0; i < n; i++) {
            l[i] = (levels >> (i * 8)) & 0xFF;
            p[i] = (progress >> (i * 8)) & 0xFF;
        }
        LEVELS.put(entityId, l);
        PROGRESS.put(entityId, p);
    }

    public static int level(int entityId, BladeKind kind) {
        int[] l = LEVELS.get(entityId);
        return l == null || kind == null ? 0 : l[kind.ordinal()];
    }

    public static int progress(int entityId, BladeKind kind) {
        int[] p = PROGRESS.get(entityId);
        return p == null || kind == null ? 0 : p[kind.ordinal()];
    }

    /** The blade kind this entity holds in its main hand, or null. */
    public static BladeKind heldKind(int entityId) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return null;
        Entity e = mc.world.getEntityById(entityId);
        if (e instanceof PlayerEntity p && p.getMainHandStack().getItem() instanceof BladeItem b) return b.kind;
        return null;
    }

    /** 0..1: how polished this player's movements are with what they hold. */
    public static float skill(int entityId) {
        return level(entityId, heldKind(entityId)) / 10f;
    }

    public static void clear() {
        LEVELS.clear();
        PROGRESS.clear();
    }
}
