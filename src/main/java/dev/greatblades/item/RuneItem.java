package dev.greatblades.item;

import dev.greatblades.util.Fx;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Power-up rune: hold it in one hand and a Great Blade in the other, then right-click.
 * The blade gains one level of the rune's enchantment (up to the max).
 */
public class RuneItem extends Item {

    private final RegistryKey<Enchantment> enchantment;
    private final int maxLevel;
    private final String enchantName;
    private final int color;

    public RuneItem(Settings settings, RegistryKey<Enchantment> enchantment, int maxLevel, String enchantName, int color) {
        super(settings);
        this.enchantment = enchantment;
        this.maxLevel = maxLevel;
        this.enchantName = enchantName;
        this.color = color;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack rune = user.getStackInHand(hand);
        ItemStack blade = user.getStackInHand(hand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND);
        if (!(world instanceof ServerWorld sw)) {
            return blade.getItem() instanceof BladeItem ? ActionResult.SUCCESS : ActionResult.PASS;
        }
        if (!(blade.getItem() instanceof BladeItem)) {
            user.sendMessage(Text.literal("Hold a greatsword or katana in your other hand to power it up.").formatted(Formatting.GRAY), true);
            return ActionResult.FAIL;
        }
        RegistryEntry<Enchantment> entry = ModEnchants.entry(sw, enchantment);
        if (entry == null) return ActionResult.FAIL;
        int level = EnchantmentHelper.getLevel(entry, blade);
        if (level >= maxLevel) {
            user.sendMessage(Text.literal(enchantName + " is already at its max level (" + roman(maxLevel) + ").").formatted(Formatting.YELLOW), true);
            return ActionResult.FAIL;
        }
        blade.addEnchantment(entry, level + 1);
        rune.decrementUnlessCreative(1, user);

        Vec3d c = user.getEntityPos().add(0, 1.0, 0);
        for (int i = 0; i < 40; i++) {
            double a = i * Math.PI * 2 / 20.0;
            double y = i / 40.0 * 2.2;
            Fx.p(sw, Fx.dust(color, 1.3f), c.add(Math.cos(a) * 1.1, y - 0.9, Math.sin(a) * 1.1), 1, 0.02, 0);
        }
        Fx.p(sw, ParticleTypes.ENCHANT, c, 60, 0.8, 0.6);
        Fx.p(sw, ParticleTypes.END_ROD, c.add(0, 0.4, 0), 18, 0.4, 0.12);
        Fx.sound(sw, c, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 0.8f);
        Fx.sound(sw, c, SoundEvents.BLOCK_BEACON_POWER_SELECT, 0.8f, 1.5f);
        Fx.sound(sw, c, SoundEvents.BLOCK_ANVIL_USE, 0.5f, 1.4f);
        user.sendMessage(Text.literal("Your blade is empowered: ").formatted(Formatting.GRAY)
                .append(Text.literal(enchantName + " " + roman(level + 1)).withColor(color)), true);
        return ActionResult.SUCCESS_SERVER;
    }

    public static String roman(int n) {
        return switch (n) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(n);
        };
    }
}
