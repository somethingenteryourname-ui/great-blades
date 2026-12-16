package dev.greatblades.item;

import net.minecraft.item.Item;

/**
 * The second blade of a pair of Twin Katanas, shown in your off hand.
 * It only exists while you hold the twins in your main hand: it can't be dropped, stored or kept
 * (it disappears anywhere except your off hand, see {@link dev.greatblades.ability.TwinBlades}).
 */
public class OffhandBladeItem extends Item {

    public final BladeTier tier;

    public OffhandBladeItem(Settings settings, BladeTier tier) {
        super(settings);
        this.tier = tier;
    }
}
