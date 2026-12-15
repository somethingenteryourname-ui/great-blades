# Great Blades

A **Minecraft 1.21.11 (Fabric)** mod for single-player survival: craft huge **greatswords** and fast **katanas**, then unleash giant slashes that show up in the air, fly forward and cut through the world, overhead slams that tear trenches into the ground, and shockwaves that rip up everything around you. Every move has a dramatic body animation (in first and third person), there are **special enchantments** and **power-up runes** that make the blades hit way harder, and crafting a blade plays a **forging animation**.

## Install

1. Install **Fabric Loader** for 1.21.11 and put **Fabric API** (for 1.21.11) in your `mods` folder.
2. Put `great-blades-1.0.0.jar` in your `mods` folder.
3. Start a world. Everything is in the **Great Blades** creative tab, or craft it (recipes below).

## Controls (change them in Options > Controls > Great Blades)

Hold a blade in your **main hand** and press:

| Key | Greatsword | Katana |
|---|---|---|
| **R** | **Crescent Wave**: wind up, then a giant crescent slash flies forward and cuts a gash through everything | **Wind Cutter**: three lightning-fast swings, each sends a thin slash flying |
| **G** | **Ground Cleave**: raise the blade over your head and slam it down, a glowing fissure tears a trench into the ground | **Flash Step**: crouch into a draw stance, dash through everything in your path, then they all get sliced |
| **H** | **Titan Quake**: leap into the air, slam down, the shockwave rips up the ground all around and launches enemies | **Thousand Cuts**: hover while a storm of slashes dices the area you aim at, then one giant X slash |

A panel next to your hotbar shows the three moves and their cooldowns. Normal hits also show a slash across the target.

If you also have Power Ascension installed, both mods use R / G / H: change one of them in Controls.

## The blades

| Blade | Damage | Speed | Moves can cut |
|---|---|---|---|
| Iron Greatsword | 9 | slow (1.0) | dirt, wood, stone |
| Diamond Greatsword | 11 | slow | + deepslate, ores |
| Netherite Greatsword | 13 | slow | + harder blocks (up to iron blocks) |
| **Titan's Cleaver** (legendary) | 17 | slow | almost everything; molten edge sets enemies on fire |
| Iron Katana | 6.5 | fast (2.0) | dirt, wood, stone |
| Diamond Katana | 8 | fast | + deepslate, ores |
| Netherite Katana | 9.5 | fast | + harder blocks |
| **Dragonfang** (legendary) | 12 | fastest (2.2) | almost everything; void edge staggers enemies |

Higher tiers also make the moves bigger, stronger and recharge faster. Blades are swords to the game, so **Sharpness, Sweeping Edge, Looting, Fire Aspect, Unbreaking and Mending** all work on them too. Moves never break bedrock, obsidian, chests, furnaces or anything else with an inventory, and never touch water or lava.

## Recipes

**Iron / Diamond Greatsword** (I = iron ingot or diamond, B = iron block or diamond block, S = stick):
```
. . I
I B .
S I .
```
**Iron / Diamond Katana** (I = iron ingot or diamond, S = stick):
```
. . I
. I .
S . .
```
**Netherite Greatsword / Katana**: smithing table, Netherite Upgrade template + the diamond blade + a netherite ingot (keeps your enchantments).

**Titan's Cleaver** (H = nether star, N = netherite ingot, G = netherite greatsword, B = blaze rod):
```
. . H
N G .
B N .
```
**Dragonfang** (H = nether star, E = echo shard, K = netherite katana, B = breeze rod):
```
. . H
E K .
B E .
```
(Crafting a legendary uses up the netherite blade, so put your enchantments on the legendary afterwards.)

## Special enchantments

You get these from the **enchanting table**, librarian villagers and loot, like any vanilla enchantment (they only go on Great Blades), or from **power-up runes**:

| Enchantment | Max | What it does |
|---|---|---|
| **Titan's Edge** | V | +2 hit damage per level (V = +10), and every move does +20% damage per level (V = double) |
| **Rending** | III | Moves cut harder blocks and make bigger, deeper cuts. Hits partly ignore armor |
| **Tempest** | III | Slashes fly faster and farther, moves recharge 12% faster per level, slightly faster swings |
| **Aftershock** | III | Your hits release a shockwave that damages and knocks back everything around the target (every 2.5 s) |

### Power-up runes

Hold a rune in one hand and a blade in the other, then **right-click**: the blade gets one more level of that enchantment (up to the max).

**Rune Stone** (A = amethyst shard, O = obsidian, L = lapis block):
```
A O A
O L O
A O A
```
Then put the Rune Stone (R) in the middle:

| Rune | Recipe |
|---|---|
| Rune of the Titan (Titan's Edge) | diamond above and below, blaze powder left and right |
| Rune of Rending | TNT above and below, flint left and right |
| Rune of Tempest | breeze rod above and below, feather left and right |
| Rune of Aftershock | magma cream above and below, iron block left and right |

## Settings

Commands (in single player you can use them without cheats):

* `/greatblades destruction false` turns off all block breaking (`true` turns it back on).
* `/greatblades drops true` makes blocks broken by moves drop as items (off by default, so big cuts don't flood the ground).
* `/greatblades nocooldown` (cheats) no cooldowns, for testing.

More settings are in `config/greatblades.json`: damage and cooldown multipliers, the most blocks one move may break, particle amount, camera shake, body animations, first person animations, the two-handed greatsword grip and the crafting animation.

## Building

GitHub builds the mod on every push (Actions tab). The finished jar is attached to the **latest** release, and a visual test runs the real game, uses every move and saves screenshots to the `fx-test` branch. To build on your PC instead: `gradle build` (Java 21), the jar ends up in `build/libs/`.
