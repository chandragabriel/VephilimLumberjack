package id.cdr.vephilimlumberjack;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class SessionManagerTest {
    private final UUID a = UUID.randomUUID(), b = UUID.randomUUID();
    private final SessionManager manager = new SessionManager();

    @Test void keepsProgressWithinTimeout() {
        var state = manager.acquire(a, "oak", 1000, 500);
        state.hits = 2;
        assertSame(state, manager.acquire(a, "oak", 1500, 500));
        assertEquals(2, state.hits);
    }
    @Test void expiresAndResetsProgress() {
        var first = manager.acquire(a, "oak", 1000, 500);
        first.hits = 2;
        manager.expire(1501, 500);
        assertEquals(0, manager.size());
        assertEquals(0, manager.acquire(a, "oak", 1501, 500).hits);
    }
    @Test void nodeChangeResetsOnlyThatPlayer() {
        var first = manager.acquire(a, "oak", 1000, 500);
        var other = manager.acquire(b, "oak", 1000, 500);
        assertNotSame(first, manager.acquire(a, "birch", 1001, 500));
        assertSame(other, manager.acquire(b, "oak", 1001, 500));
        assertEquals(2, manager.size());
    }
    @Test void cancelAndClearAreIdempotent() {
        manager.acquire(a, "oak", 1000, 500);
        manager.acquire(b, "oak", 1000, 500);
        manager.cancel(a);
        manager.cancel(a);
        assertEquals(1, manager.size());
        manager.clear();
        manager.clear();
        assertEquals(0, manager.size());
    }
}
