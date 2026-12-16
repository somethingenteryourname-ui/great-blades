package dev.greatblades.client;

import dev.greatblades.item.BladeItem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

/** Small panel right of the hotbar while you hold a blade: the three moves, their keys and cooldowns. */
public final class BladeHud {

    /** Cooldown ticks left / total for R, G, H (counted down on the client). */
    static final int[] LEFT = new int[3];
    static final int[] TOTAL = new int[3];

    private BladeHud() {
    }

    public static void setCooldown(int slot, int ticks, int total) {
        if (slot < 0 || slot > 2) return;
        LEFT[slot] = ticks;
        TOTAL[slot] = Math.max(1, total);
    }

    public static void tick() {
        for (int i = 0; i < 3; i++) if (LEFT[i] > 0) LEFT[i]--;
    }

    public static void clear() {
        for (int i = 0; i < 3; i++) {
            LEFT[i] = 0;
            TOTAL[i] = 1;
        }
    }

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        ItemStack main = mc.player.getMainHandStack();
        if (!(main.getItem() instanceof BladeItem blade)) return;
        TextRenderer tr = mc.textRenderer;
        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        int x = sw / 2 + 98;
        int rowH = 11;
        int w = 132;
        int y = sh - 4 * rowH - 4;
        if (x + w > sw - 2) {
            // narrow window: put the panel above the hotbar instead
            x = 4;
            y = 4;
        }
        int col = 0xFF000000 | blade.color;
        ctx.fill(x - 2, y - 2, x + w, y + 4 * rowH, 0x88000000);
        ctx.fill(x - 2, y - 2, x, y + 4 * rowH, col);
        // mastery row
        int lvl = ClientMastery.level(mc.player.getId(), blade.kind);
        int prog = ClientMastery.progress(mc.player.getId(), blade.kind);
        int my = y + 3 * rowH;
        String ml = "Mastery " + lvl + (lvl >= 10 ? " (max)" : "");
        ctx.drawText(tr, Text.literal(ml), x + 3, my + 1, 0xFFFFD24A, true);
        int mbx = x + w - 30, mbw = 26;
        ctx.fill(mbx, my + 3, mbx + mbw, my + 7, 0xFF1E1E1E);
        ctx.fill(mbx, my + 3, mbx + Math.round(mbw * (lvl >= 10 ? 1f : prog / 100f)), my + 7, 0xFFFFD24A);
        for (int i = 0; i < 3; i++) {
            int ry = y + i * rowH;
            String key = keyName(i);
            String label = "[" + key + "] " + blade.kind.moves[i];
            boolean ready = LEFT[i] <= 0;
            ctx.drawText(tr, Text.literal(label), x + 3, ry + 1, ready ? 0xFFFFFFFF : 0xFF9A9A9A, true);
            int bx = x + w - 30, bw = 26;
            ctx.fill(bx, ry + 1, bx + bw, ry + 9, 0xFF1E1E1E);
            if (ready) {
                ctx.fill(bx, ry + 1, bx + bw, ry + 9, col);
            } else {
                float f = 1f - LEFT[i] / (float) TOTAL[i];
                ctx.fill(bx, ry + 1, bx + Math.round(bw * f), ry + 9, 0xFF5A5A5A);
                String secs = String.format("%.1f", LEFT[i] / 20f);
                ctx.drawText(tr, Text.literal(secs), bx + (bw - tr.getWidth(secs)) / 2, ry + 1, 0xFFFF9090, true);
            }
        }
    }

    private static String keyName(int slot) {
        try {
            var key = switch (slot) {
                case 0 -> GreatBladesClient.moveR;
                case 1 -> GreatBladesClient.moveG;
                default -> GreatBladesClient.moveH;
            };
            String s = key.getBoundKeyLocalizedText().getString();
            return s.length() > 4 ? s.substring(0, 4) : s.toUpperCase();
        } catch (Throwable t) {
            return slot == 0 ? "R" : slot == 1 ? "G" : "H";
        }
    }
}
