package id.rzfan.heroes.network;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client mirror of the server's hero snapshots. This class must stay free of any
 * client-only API: the payload handler that fills it is registered on both sides.
 */
public final class HeroClientState {

    public record Snapshot(int entityId, boolean fullSet, float daya,
                           long fistReadyAt, long handsReadyAt, long stormReadyAt,
                           long strikeAt, int castAbility, long castUntil) {

        public float charge() {
            return Math.min(1.0F, Math.max(0.0F, this.daya / 100.0F));
        }
    }

    private static final Map<Integer, Snapshot> SNAPSHOTS = new ConcurrentHashMap<>();

    public static void accept(HeroSyncPayload payload) {
        SNAPSHOTS.put(payload.entityId(), new Snapshot(
                payload.entityId(),
                payload.fullSet(),
                payload.daya(),
                payload.fistReadyAt(),
                payload.handsReadyAt(),
                payload.stormReadyAt(),
                payload.strikeAt(),
                payload.castAbility(),
                payload.castUntil()));
    }

    public static Snapshot get(int entityId) {
        return SNAPSHOTS.get(entityId);
    }

    public static void forget(int entityId) {
        SNAPSHOTS.remove(entityId);
    }

    public static void clear() {
        SNAPSHOTS.clear();
    }

    private HeroClientState() {
    }
}
