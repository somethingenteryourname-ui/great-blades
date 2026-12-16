package dev.greatblades.item;

/** Greatswords hit slow and huge, katanas are fast and precise. Each kind has its own three moves. */
public enum BladeKind {
    GREATSWORD("Greatsword", new String[]{"Crescent Wave", "Ground Cleave", "Titan Quake"},
            new String[]{"A giant slash flies forward, cutting through everything", "Overhead slam that tears a trench into the ground", "Leap up and slam down: a shockwave that rips up the ground"},
            new int[]{50, 120, 300}),
    KATANA("Katana", new String[]{"Wind Cutter", "Flash Step", "Thousand Cuts"},
            new String[]{"Three fast flying slashes", "Dash through enemies, then they get sliced", "A storm of slashes dices everything around the target"},
            new int[]{40, 100, 320}),
    DUAL("Twin Katanas", new String[]{"Cross Fang", "Whirlwind", "Petal Storm"},
            new String[]{"Two slashes cross into a flying X", "Spin into a storm of blades that pulls enemies in", "Flash from enemy to enemy, slicing each one"},
            new int[]{45, 110, 340});

    public final String label;

    public String masteryName() {
        return switch (this) {
            case GREATSWORD -> "Greatsword";
            case KATANA -> "Katana";
            case DUAL -> "Twin Blade";
        };
    }

    public final String[] moves;
    public final String[] moveInfo;
    /** Base cooldowns in ticks for R, G, H. */
    public final int[] cooldowns;

    BladeKind(String label, String[] moves, String[] moveInfo, int[] cooldowns) {
        this.label = label;
        this.moves = moves;
        this.moveInfo = moveInfo;
        this.cooldowns = cooldowns;
    }
}
