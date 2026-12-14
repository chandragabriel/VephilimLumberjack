package id.cdr.vephilimlumberjack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Main-thread-owned session registry. Legacy hits are the first session type. */
public final class SessionManager {
    private final Map<UUID, HitState> states = new HashMap<>();

    public HitState acquire(UUID player, String nodeId, long now, long timeout) {
        HitState state = states.get(player);
        if (state == null || !state.nodeId.equals(nodeId) || now - state.lastActivity > timeout) {
            state = new HitState(nodeId, now);
            states.put(player, state);
        }
        return state;
    }

    public void cancel(UUID player) { states.remove(player); }
    public void clear() { states.clear(); }
    public int size() { return states.size(); }
    public void expire(long now, long timeout) {
        states.values().removeIf(state -> now - state.lastActivity > timeout);
    }

    public static final class HitState {
        final String nodeId;
        long lastHit;
        long lastActivity;
        int hits;
        private HitState(String nodeId, long now) {
            this.nodeId = nodeId;
            this.lastActivity = now;
        }
    }
}
