package dev.greatblades.item;

import net.minecraft.util.Rarity;

/** How strong a blade's moves are, how hard the blocks are that they can cut, and how fast they recharge. */
public enum BladeTier {
    IRON("Iron", 1.0f, 2.2f, 1.0f, Rarity.COMMON),
    DIAMOND("Diamond", 1.3f, 3.6f, 0.92f, Rarity.UNCOMMON),
    NETHERITE("Netherite", 1.65f, 6.0f, 0.85f, Rarity.RARE),
    LEGENDARY("Legendary", 2.2f, 12.0f, 0.75f, Rarity.EPIC);

    public final String label;
    /** Multiplies the damage and size of the moves. */
    public final float power;
    /** Hardest block the moves can cut (stone 1.5, deepslate 3, ores 3, iron block 5, obsidian 50 = never). */
    public final float cutHardness;
    public final float cooldownFactor;
    public final Rarity rarity;

    BladeTier(String label, float power, float cutHardness, float cooldownFactor, Rarity rarity) {
        this.label = label;
        this.power = power;
        this.cutHardness = cutHardness;
        this.cooldownFactor = cooldownFactor;
        this.rarity = rarity;
    }
}
