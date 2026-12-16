package dev.greatblades.item;

import dev.greatblades.ability.Forge;
import dev.greatblades.ability.MeleeFx;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

/** A greatsword or katana. Its moves are used with R / G / H while it is in your main hand. */
public class BladeItem extends Item {

    public final BladeKind kind;
    public final BladeTier tier;
    /** Color of this blade's slashes. */
    public final int color;
    /** Second color (core / sparks). */
    public final int accent;
    public final String displayName;
    /** For Twin Katanas: the blade shown in your off hand. */
    public Item offhand;

    public BladeItem(Settings settings, BladeKind kind, BladeTier tier, int color, int accent, String displayName) {
        super(settings);
        this.kind = kind;
        this.tier = tier;
        this.color = color;
        this.accent = accent;
        this.displayName = displayName;
    }

    public boolean isGreatsword() {
        return kind == BladeKind.GREATSWORD;
    }

    public boolean isTwin() {
        return kind == BladeKind.DUAL;
    }

    @Override
    public void postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        super.postHit(stack, target, attacker);
        if (attacker instanceof ServerPlayerEntity player) MeleeFx.onHit(player, stack, this, target);
    }

    @Override
    public void onCraftByPlayer(ItemStack stack, PlayerEntity player) {
        super.onCraftByPlayer(stack, player);
        if (player instanceof ServerPlayerEntity sp) Forge.play(sp, stack, this);
    }
}
