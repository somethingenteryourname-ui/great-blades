package dev.greatblades.item;

import dev.greatblades.GreatBlades;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ToolMaterial;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Rarity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class ModItems {

    public static final List<Item> ALL = new ArrayList<>();
    public static final List<BladeItem> BLADES = new ArrayList<>();

    public static BladeItem IRON_GREATSWORD, DIAMOND_GREATSWORD, NETHERITE_GREATSWORD, TITANS_CLEAVER;
    public static BladeItem IRON_KATANA, DIAMOND_KATANA, NETHERITE_KATANA, DRAGONFANG;
    public static BladeItem TWIN_IRON, TWIN_DIAMOND, TWIN_NETHERITE, TWIN_DRAGONFANG;
    public static Item RUNE_STONE, RUNE_TITAN, RUNE_RENDING, RUNE_TEMPEST, RUNE_AFTERSHOCK;

    private ModItems() {
    }

    private static Text gray(String s) {
        return Text.literal(s).styled(st -> st.withItalic(false).withColor(Formatting.GRAY));
    }

    private static Text colored(String s, int rgb) {
        return Text.literal(s).styled(st -> st.withItalic(false).withColor(rgb));
    }

    private static <T extends Item> T register(String name, Function<Item.Settings, T> factory, Item.Settings settings) {
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, GreatBlades.id(name));
        T item = factory.apply(settings.registryKey(key));
        Registry.register(Registries.ITEM, key, item);
        ALL.add(item);
        return item;
    }

    private static BladeItem blade(String id, String name, BladeKind kind, BladeTier tier, ToolMaterial material,
                                   float damage, float speed, int durability, int color, int accent) {
        List<Text> lore = new ArrayList<>();
        lore.add(colored(tier.label + " " + kind.label, color));
        if (kind == BladeKind.DUAL) lore.add(gray("One blade in each hand (keep your off hand free)"));
        String[] keys = {"R", "G", "H"};
        for (int i = 0; i < 3; i++) {
            lore.add(colored("[" + keys[i] + "] " + kind.moves[i], 0xFFFFFF));
            lore.add(gray("    " + kind.moveInfo[i]));
        }
        if (tier == BladeTier.LEGENDARY) {
            lore.add(colored(kind == BladeKind.GREATSWORD ? "Molten edge: every hit sets enemies on fire" : "Void edge: every hit staggers enemies", accent));
        }
        lore.add(gray("Mastery grows the more you fight with it"));
        Item.Settings settings = new Item.Settings().sword(material, damage, speed).rarity(tier.rarity)
                .component(DataComponentTypes.LORE, new LoreComponent(lore));
        if (durability > 0) settings = settings.maxDamage(durability);
        if (tier == BladeTier.NETHERITE || tier == BladeTier.LEGENDARY) settings = settings.fireproof();
        BladeItem item = register(id, s -> new BladeItem(s, kind, tier, color, accent, name), settings);
        BLADES.add(item);
        return item;
    }

    private static BladeItem twin(String id, String name, BladeTier tier, ToolMaterial material, float damage, float speed,
                                  int durability, String offhandId, int color, int accent) {
        BladeItem twin = blade(id, name, BladeKind.DUAL, tier, material, damage, speed, durability, color, accent);
        Item.Settings off = new Item.Settings().maxCount(1).rarity(tier.rarity)
                .component(DataComponentTypes.LORE, new LoreComponent(List.of(gray("The second blade of your twins."))));
        if (tier == BladeTier.NETHERITE || tier == BladeTier.LEGENDARY) off = off.fireproof();
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, GreatBlades.id(offhandId));
        OffhandBladeItem offhand = new OffhandBladeItem(off.registryKey(key), tier);
        Registry.register(Registries.ITEM, key, offhand);   // not in the creative tab
        twin.offhand = offhand;
        return twin;
    }

    private static Item rune(String id, net.minecraft.registry.RegistryKey<net.minecraft.enchantment.Enchantment> ench,
                             int max, String enchName, String what, int color) {
        return register(id, s -> new RuneItem(s, ench, max, enchName, color), new Item.Settings().maxCount(16).rarity(Rarity.RARE)
                .component(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
                .component(DataComponentTypes.LORE, new LoreComponent(List.of(
                        colored("Power-up: " + enchName + " (max " + RuneItem.roman(max) + ")", color),
                        gray(what),
                        gray("Hold a greatsword or katana in your other"),
                        gray("hand and right-click to add one level.")))));
    }

    public static void init() {
        // Greatswords: slow, huge hits. Damage = 1 + material bonus + value here.
        IRON_GREATSWORD = blade("iron_greatsword", "Iron Greatsword", BladeKind.GREATSWORD, BladeTier.IRON,
                ToolMaterial.IRON, 6.0f, -3.0f, 520, 0xDCE6F0, 0xFFFFFF);
        DIAMOND_GREATSWORD = blade("diamond_greatsword", "Diamond Greatsword", BladeKind.GREATSWORD, BladeTier.DIAMOND,
                ToolMaterial.DIAMOND, 7.0f, -3.0f, 2400, 0x4DF0E8, 0xC8FFFB);
        NETHERITE_GREATSWORD = blade("netherite_greatsword", "Netherite Greatsword", BladeKind.GREATSWORD, BladeTier.NETHERITE,
                ToolMaterial.NETHERITE, 8.0f, -3.0f, 3000, 0xFF3B3B, 0xFFB08A);
        TITANS_CLEAVER = blade("titans_cleaver", "Titan's Cleaver", BladeKind.GREATSWORD, BladeTier.LEGENDARY,
                ToolMaterial.NETHERITE, 12.0f, -3.0f, 5000, 0xFF8A1A, 0xFFE066);

        // Katanas: fast and precise.
        IRON_KATANA = blade("iron_katana", "Iron Katana", BladeKind.KATANA, BladeTier.IRON,
                ToolMaterial.IRON, 3.5f, -2.0f, 0, 0xDCE6F0, 0xFFFFFF);
        DIAMOND_KATANA = blade("diamond_katana", "Diamond Katana", BladeKind.KATANA, BladeTier.DIAMOND,
                ToolMaterial.DIAMOND, 4.0f, -2.0f, 0, 0x4DF0E8, 0xC8FFFB);
        NETHERITE_KATANA = blade("netherite_katana", "Netherite Katana", BladeKind.KATANA, BladeTier.NETHERITE,
                ToolMaterial.NETHERITE, 4.5f, -2.0f, 0, 0xFF3B3B, 0xFFB08A);
        DRAGONFANG = blade("dragonfang", "Dragonfang", BladeKind.KATANA, BladeTier.LEGENDARY,
                ToolMaterial.NETHERITE, 7.0f, -1.8f, 4500, 0xC04DFF, 0xF2C9FF);

        // Twin Katanas: two katanas crafted together, one in each hand. Faster and stronger.
        TWIN_IRON = twin("twin_iron_katanas", "Twin Iron Katanas", BladeTier.IRON, ToolMaterial.IRON, 5.5f, -1.7f, 520, "offhand_iron_katana", 0xDCE6F0, 0xFFFFFF);
        TWIN_DIAMOND = twin("twin_diamond_katanas", "Twin Diamond Katanas", BladeTier.DIAMOND, ToolMaterial.DIAMOND, 6.0f, -1.7f, 3100, "offhand_diamond_katana", 0x4DF0E8, 0xC8FFFB);
        TWIN_NETHERITE = twin("twin_netherite_katanas", "Twin Netherite Katanas", BladeTier.NETHERITE, ToolMaterial.NETHERITE, 6.5f, -1.7f, 4000, "offhand_netherite_katana", 0xFF3B3B, 0xFFB08A);
        TWIN_DRAGONFANG = twin("twin_dragonfangs", "Twin Dragonfangs", BladeTier.LEGENDARY, ToolMaterial.NETHERITE, 9.0f, -1.5f, 9000, "offhand_dragonfang", 0xC04DFF, 0xF2C9FF);

        RUNE_STONE = register("rune_stone", Item::new, new Item.Settings().rarity(Rarity.UNCOMMON)
                .component(DataComponentTypes.LORE, new LoreComponent(List.of(gray("Blank rune. Craft it into a power-up rune.")))));
        RUNE_TITAN = rune("rune_of_the_titan", ModEnchants.TITANS_EDGE, 5, "Titan's Edge",
                "Way more damage for hits and every move.", 0xFFB347);
        RUNE_RENDING = rune("rune_of_rending", ModEnchants.RENDING, 3, "Rending",
                "Bigger, deeper cuts that break harder blocks.", 0xFF5A5A);
        RUNE_TEMPEST = rune("rune_of_tempest", ModEnchants.TEMPEST, 3, "Tempest",
                "Slashes fly farther, moves recharge faster.", 0x7FE3FF);
        RUNE_AFTERSHOCK = rune("rune_of_aftershock", ModEnchants.AFTERSHOCK, 3, "Aftershock",
                "Your hits release a knockback shockwave.", 0xC7A6FF);

        Registry.register(Registries.ITEM_GROUP, GreatBlades.id("main"), FabricItemGroup.builder()
                .icon(() -> new ItemStack(TITANS_CLEAVER))
                .displayName(Text.literal("Great Blades"))
                .entries((context, entries) -> {
                    for (Item item : ALL) entries.add(item);
                })
                .build());
    }
}
