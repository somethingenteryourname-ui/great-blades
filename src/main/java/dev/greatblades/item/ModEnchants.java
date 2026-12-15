package dev.greatblades.item;

import dev.greatblades.GreatBlades;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.World;

/**
 * The blade enchantments. They are data driven (data/greatblades/enchantment/*.json): you get them from the
 * enchanting table, librarians and loot like any vanilla enchantment, or from the power-up Runes.
 */
public final class ModEnchants {

    /** +2 melee damage per level, and +20% damage per level for every move. */
    public static final RegistryKey<Enchantment> TITANS_EDGE = key("titans_edge");
    /** Moves cut harder blocks and make bigger, deeper cuts. */
    public static final RegistryKey<Enchantment> RENDING = key("rending");
    /** Slashes fly farther and faster, moves recharge faster. */
    public static final RegistryKey<Enchantment> TEMPEST = key("tempest");
    /** Hits send out a small shockwave that knocks enemies back. */
    public static final RegistryKey<Enchantment> AFTERSHOCK = key("aftershock");

    private ModEnchants() {
    }

    private static RegistryKey<Enchantment> key(String name) {
        return RegistryKey.of(RegistryKeys.ENCHANTMENT, GreatBlades.id(name));
    }

    public static RegistryEntry<Enchantment> entry(World w, RegistryKey<Enchantment> key) {
        try {
            return w.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT).getOrThrow(key);
        } catch (Throwable t) {
            return null;
        }
    }

    public static int level(World w, ItemStack stack, RegistryKey<Enchantment> key) {
        if (stack.isEmpty()) return 0;
        RegistryEntry<Enchantment> e = entry(w, key);
        return e == null ? 0 : EnchantmentHelper.getLevel(e, stack);
    }
}
