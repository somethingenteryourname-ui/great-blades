package dev.greatblades;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Settings, saved in config/greatblades.json.
 * The world settings can also be changed in game with /greatblades (see {@link BladeCommands}).
 */
public final class Config {

    private static Config INSTANCE = new Config();

    // ---- world
    /** Slashes, cleaves and shockwaves really cut and break blocks. */
    public boolean destruction = true;
    /** Blocks broken by blade moves drop as items (off by default so big cuts don't flood the ground with items). */
    public boolean dropBrokenBlocks = false;
    /** Most blocks one move may break (keeps the game smooth). */
    public int maxBlocksPerMove = 900;

    // ---- balance
    public double damageMultiplier = 1.0;
    public double cooldownMultiplier = 1.0;

    // ---- visuals (client)
    public double particleDensity = 1.0;
    public boolean cameraShake = true;
    public boolean bodyAnimations = true;
    public boolean firstPersonAnimations = true;
    public boolean twoHandedGreatswordGrip = true;
    public boolean craftingAnimation = true;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static Config get() {
        return INSTANCE;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("greatblades.json");
    }

    public static void load() {
        try {
            Path f = file();
            if (Files.exists(f)) {
                try (Reader r = Files.newBufferedReader(f)) {
                    Config c = GSON.fromJson(r, Config.class);
                    if (c != null) INSTANCE = c;
                }
            }
        } catch (Throwable t) {
            GreatBlades.LOG.warn("Could not read Great Blades settings, using defaults", t);
        }
        save();
    }

    public static void save() {
        try {
            INSTANCE.clamp();
            Files.createDirectories(file().getParent());
            try (Writer w = Files.newBufferedWriter(file())) {
                GSON.toJson(INSTANCE, w);
            }
        } catch (Throwable t) {
            GreatBlades.LOG.warn("Could not save Great Blades settings", t);
        }
    }

    private void clamp() {
        maxBlocksPerMove = Math.max(0, Math.min(5000, maxBlocksPerMove));
        damageMultiplier = Math.max(0.1, Math.min(10, damageMultiplier));
        cooldownMultiplier = Math.max(0.1, Math.min(5, cooldownMultiplier));
        particleDensity = Math.max(0.2, Math.min(1, particleDensity));
    }
}
