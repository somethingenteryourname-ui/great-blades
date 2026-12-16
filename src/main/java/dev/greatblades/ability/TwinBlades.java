package dev.greatblades.ability;

import dev.greatblades.item.BladeItem;
import dev.greatblades.item.OffhandBladeItem;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;

/**
 * Twin Katanas: while you hold the twins in your main hand, the second blade appears in your (empty) off hand.
 * That second blade can't be kept: anywhere except the off hand it vanishes, and it is removed before you die.
 */
public final class TwinBlades {

    private TwinBlades() {
    }

    public static void tick(ServerPlayerEntity p) {
        ItemStack main = p.getMainHandStack();
        ItemStack off = p.getOffHandStack();
        PlayerInventory inv = p.getInventory();

        // a second blade anywhere but the off hand (or in the main hand after swapping hands) disappears
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (s.isEmpty() || !(s.getItem() instanceof OffhandBladeItem)) continue;
            if (s == off) continue;
            inv.setStack(i, ItemStack.EMPTY);
        }
        if (p.currentScreenHandler != null) {
            ItemStack cursor = p.currentScreenHandler.getCursorStack();
            if (!cursor.isEmpty() && cursor.getItem() instanceof OffhandBladeItem) p.currentScreenHandler.setCursorStack(ItemStack.EMPTY);
        }
        main = p.getMainHandStack();
        off = p.getOffHandStack();

        boolean twins = main.getItem() instanceof BladeItem b && b.isTwin() && b.offhand != null;
        if (twins) {
            BladeItem b = (BladeItem) main.getItem();
            if (off.isEmpty() || (off.getItem() instanceof OffhandBladeItem && off.getItem() != b.offhand)) {
                p.setStackInHand(Hand.OFF_HAND, new ItemStack(b.offhand));
            }
        } else if (off.getItem() instanceof OffhandBladeItem) {
            p.setStackInHand(Hand.OFF_HAND, ItemStack.EMPTY);
        }
    }

    /** Removes the second blade completely (before death, so it is never dropped). */
    public static void clear(ServerPlayerEntity p) {
        PlayerInventory inv = p.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (!s.isEmpty() && s.getItem() instanceof OffhandBladeItem) inv.setStack(i, ItemStack.EMPTY);
        }
    }
}
