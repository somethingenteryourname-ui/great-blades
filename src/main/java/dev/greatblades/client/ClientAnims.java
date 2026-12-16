package dev.greatblades.client;

import dev.greatblades.item.Anim;

import java.util.HashMap;
import java.util.Map;

/** Which player is playing which body animation right now (by entity id), on this client. */
public final class ClientAnims {

    public record Playing(Anim anim, long startMs) {
        public float progress(long nowMs) {
            return (nowMs - startMs) / (anim.ticks * 50f);
        }
    }

    private static final Map<Integer, Playing> PLAYING = new HashMap<>();

    private ClientAnims() {
    }

    public static void start(int entityId, Anim anim) {
        if (anim == null) return;
        PLAYING.put(entityId, new Playing(anim, System.currentTimeMillis()));
    }

    /** The animation this entity is playing, or null. */
    public static Playing get(int entityId) {
        Playing p = PLAYING.get(entityId);
        if (p == null) return null;
        if (p.progress(System.currentTimeMillis()) >= 1f) {
            PLAYING.remove(entityId);
            followUp(entityId, p.anim());
            return get(entityId);
        }
        return p;
    }

    /** Mastered fighters (mastery 6+) finish every move with a flourish of the blade. */
    private static void followUp(int entityId, Anim finished) {
        if (finished == Anim.FLOURISH || finished == Anim.RAISE) return;
        if (ClientMastery.level(entityId, ClientMastery.heldKind(entityId)) >= 6) start(entityId, Anim.FLOURISH);
    }

    public static void clear() {
        PLAYING.clear();
    }
}
