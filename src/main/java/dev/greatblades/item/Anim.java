package dev.greatblades.item;

/** Body animations, played on the client for whoever used a move (sent by id). */
public enum Anim {
    /** greatsword: wind up to the side, huge horizontal swing */
    GS_WIDE(18),
    /** greatsword: both hands high over the head, then slam down */
    GS_OVERHEAD(24),
    /** greatsword: leap with the blade raised, slam into the ground */
    GS_LEAP(36),
    /** katana: three fast alternating diagonal slashes */
    KT_TRIPLE(18),
    /** katana: crouched draw stance, dash, blade held out, then sheathe */
    KT_DASH(26),
    /** katana: spinning flurry of cuts, then a final rising cut */
    KT_FLURRY(38),
    /** raise the freshly forged blade to the sky */
    RAISE(40),
    /** twin katanas: both blades raised crossed, then slashed outward */
    DUAL_CROSS(18),
    /** twin katanas: arms out, spinning */
    DUAL_SPIN(34),
    /** twin katanas: fast alternating slashes from both hands */
    DUAL_CHAIN(40),
    /** after a move, a mastered fighter flicks and twirls the blade (client only) */
    FLOURISH(16);

    /** Length in ticks. */
    public final int ticks;

    Anim(int ticks) {
        this.ticks = ticks;
    }

    public static Anim byId(int id) {
        Anim[] all = values();
        return id >= 0 && id < all.length ? all[id] : null;
    }
}
