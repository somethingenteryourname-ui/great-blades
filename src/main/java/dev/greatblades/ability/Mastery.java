package dev.greatblades.ability;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import dev.greatblades.GreatBlades;
import dev.greatblades.item.BladeItem;
import dev.greatblades.item.BladeKind;
import dev.greatblades.net.MasteryS2C;
import dev.greatblades.util.Fx;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.Vec3d;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Blade mastery: the longer you fight with a kind of blade (greatswords, katanas, twin katanas),
 * the better you get with it, from level 0 to 10.
 * You earn mastery by hitting (2), using moves (4), defeating enemies (6) and simply wielding the blade (1 every 15 s).
 * Each level: +0.35 hit damage, +2.5% attack speed, +5% move damage, 2.5% faster recharge,
 * and your swings and moves get cleaner, wider and more professional. Saved with the world.
 */
public final class Mastery {

    public static final int MAX = 10;
    private static final Identifier DMG_ID = GreatBlades.id("mastery_damage");
    private static final Identifier SPEED_ID = GreatBlades.id("mastery_speed");

    private static Map<String, int[]> XP = new HashMap<>();
    private static final Map<UUID, Integer> WIELD = new HashMap<>();
    private static Path file;
    private static boolean dirty;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private Mastery() {
    }

    /** Mastery points needed to go from {@code level} to the next. */
    public static int cost(int level) {
        return 30 * (level + 1);
    }

    public static int levelOf(int xp) {
        int lvl = 0;
        while (lvl < MAX && xp >= cost(lvl)) {
            xp -= cost(lvl);
            lvl++;
        }
        return lvl;
    }

    /** Progress toward the next level, 0..100. */
    public static int progressOf(int xp) {
        int lvl = 0;
        while (lvl < MAX && xp >= cost(lvl)) {
            xp -= cost(lvl);
            lvl++;
        }
        return lvl >= MAX ? 100 : (int) (100.0 * xp / cost(lvl));
    }

    public static int totalFor(int level) {
        int t = 0;
        for (int i = 0; i < Math.min(level, MAX); i++) t += cost(i);
        return t;
    }

    private static int[] data(ServerPlayerEntity p) {
        return XP.computeIfAbsent(p.getUuidAsString(), u -> new int[BladeKind.values().length]);
    }

    public static int level(ServerPlayerEntity p, BladeKind kind) {
        return levelOf(data(p)[kind.ordinal()]);
    }

    public static void add(ServerPlayerEntity p, BladeKind kind, int amount) {
        int[] d = data(p);
        int before = levelOf(d[kind.ordinal()]);
        d[kind.ordinal()] = Math.min(totalFor(MAX), d[kind.ordinal()] + amount);
        int after = levelOf(d[kind.ordinal()]);
        dirty = true;
        if (after > before) levelUp(p, kind, after);
        sync(p);
    }

    public static void set(ServerPlayerEntity p, BladeKind kind, int level) {
        data(p)[kind.ordinal()] = totalFor(Math.max(0, Math.min(MAX, level)));
        dirty = true;
        sync(p);
    }

    private static void levelUp(ServerPlayerEntity p, BladeKind kind, int level) {
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        Vec3d c = p.getEntityPos().add(0, 1.0, 0);
        String msg = switch (level) {
            case 3 -> "Your swings flow into combos.";
            case 6 -> "Overhead cuts unlocked. You flourish your blade after moves.";
            case 9 -> "Rising cuts and thrusts. Your blade leaves a trail.";
            case 10 -> "You have mastered the blade.";
            default -> "Your movements grow sharper.";
        };
        p.sendMessage(Text.literal(kind.masteryName() + " Mastery " + level + "! ").formatted(Formatting.GOLD)
                .append(Text.literal(msg).formatted(Formatting.YELLOW)), true);
        Fx.sound(w, c, SoundEvents.ENTITY_PLAYER_LEVELUP, 0.9f, 1.3f);
        Fx.sound(w, c, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 0.8f);
        for (int i = 0; i < 30; i++) {
            double a = i * Math.PI * 2 / 30;
            Fx.p(w, Fx.dust(0xFFD24A, 1.0f), c.add(Math.cos(a) * 0.9, -0.6 + i / 30.0 * 1.8, Math.sin(a) * 0.9), 1, 0.02, 0);
        }
        Fx.p(w, ParticleTypes.END_ROD, c.add(0, 0.6, 0), 12, 0.3, 0.08);
    }

    // ---------------------------------------------------------------- ticking

    public static void tick(MinecraftServer server, long now) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ItemStack main = p.getMainHandStack();
            BladeKind kind = main.getItem() instanceof BladeItem b ? b.kind : null;
            if (now % 10 == 0) applyBonuses(p, kind);
            if (kind != null && now % 20 == 0 && !p.isSpectator()) {
                int t = WIELD.merge(p.getUuid(), 20, Integer::sum);
                if (t >= 300) {
                    WIELD.put(p.getUuid(), 0);
                    add(p, kind, 1);
                }
            }
        }
        if (dirty && now % 6000 == 0) save();
    }

    private static void applyBonuses(ServerPlayerEntity p, BladeKind kind) {
        int lvl = kind == null ? 0 : level(p, kind);
        modifier(p, EntityAttributes.ATTACK_DAMAGE, DMG_ID, 0.35 * lvl, EntityAttributeModifier.Operation.ADD_VALUE);
        modifier(p, EntityAttributes.ATTACK_SPEED, SPEED_ID, 0.025 * lvl, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    private static void modifier(ServerPlayerEntity p, RegistryEntry<EntityAttribute> attr, Identifier id, double value,
                                 EntityAttributeModifier.Operation op) {
        EntityAttributeInstance inst = p.getAttributeInstance(attr);
        if (inst == null) return;
        EntityAttributeModifier cur = inst.getModifier(id);
        if (cur != null && Math.abs(cur.value() - value) < 1e-6) return;
        if (cur == null && value == 0) return;
        inst.removeModifier(id);
        if (value != 0) inst.addTemporaryModifier(new EntityAttributeModifier(id, value, op));
    }

    // ---------------------------------------------------------------- client sync

    private static MasteryS2C packet(ServerPlayerEntity p) {
        int[] d = data(p);
        int levels = 0, progress = 0;
        for (int i = 0; i < d.length; i++) {
            levels |= levelOf(d[i]) << (i * 8);
            progress |= progressOf(d[i]) << (i * 8);
        }
        return new MasteryS2C(p.getId(), levels, progress);
    }

    /** Tells everyone this player's mastery (others need it too: it changes how their swings look). */
    public static void sync(ServerPlayerEntity p) {
        MinecraftServer server = ((ServerWorld) p.getEntityWorld()).getServer();
        MasteryS2C pkt = packet(p);
        for (ServerPlayerEntity other : server.getPlayerManager().getPlayerList()) {
            if (ServerPlayNetworking.canSend(other, MasteryS2C.ID)) ServerPlayNetworking.send(other, pkt);
        }
    }

    public static void onJoin(ServerPlayerEntity p, MinecraftServer server) {
        for (ServerPlayerEntity other : server.getPlayerManager().getPlayerList()) {
            if (other != p && ServerPlayNetworking.canSend(p, MasteryS2C.ID)) ServerPlayNetworking.send(p, packet(other));
        }
        sync(p);
    }

    public static void onLeave(ServerPlayerEntity p) {
        WIELD.remove(p.getUuid());
    }

    // ---------------------------------------------------------------- saving (one file per world)

    public static void load(MinecraftServer server) {
        file = server.getSavePath(WorldSavePath.ROOT).resolve("greatblades_mastery.json");
        XP = new HashMap<>();
        try {
            if (Files.exists(file)) {
                Type type = new TypeToken<Map<String, int[]>>() { }.getType();
                try (Reader r = Files.newBufferedReader(file)) {
                    Map<String, int[]> m = GSON.fromJson(r, type);
                    if (m != null) {
                        for (Map.Entry<String, int[]> e : m.entrySet()) {
                            int[] v = new int[BladeKind.values().length];
                            System.arraycopy(e.getValue(), 0, v, 0, Math.min(v.length, e.getValue().length));
                            XP.put(e.getKey(), v);
                        }
                    }
                }
            }
        } catch (Throwable t) {
            GreatBlades.LOG.warn("Could not read blade mastery", t);
        }
        dirty = false;
    }

    public static void save() {
        if (file == null) return;
        try {
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file)) {
                GSON.toJson(XP, w);
            }
            dirty = false;
        } catch (Throwable t) {
            GreatBlades.LOG.warn("Could not save blade mastery", t);
        }
    }

    public static void clear() {
        XP = new HashMap<>();
        WIELD.clear();
        file = null;
    }
}
