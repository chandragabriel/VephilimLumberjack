package id.cdr.vephilimlumberjack;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProcessingGateTest {
    @Test void waitsUntilExactDeadline() {
        var p = new ProcessingGate(100, 200);
        assertFalse(p.claim(299));
        assertEquals(99, p.percent(299));
        assertEquals(ProcessingGate.State.READY, p.state(300));
        assertTrue(p.claim(300));
    }
    @Test void completionIsOneShot() {
        var p = new ProcessingGate(0, 20);
        assertTrue(p.claim(20));
        assertFalse(p.claim(20));
        assertFalse(p.claim(100));
        assertEquals(ProcessingGate.State.CLAIMED, p.state(100));
    }
    @Test void cancellationPreventsReward() {
        var p = new ProcessingGate(0, 20);
        p.cancel();
        assertFalse(p.claim(100));
        assertEquals(ProcessingGate.State.CANCELLED, p.state(100));
    }
    @Test void cancellationAfterReadyPreventsReward() {
        var p = new ProcessingGate(0, 20);
        assertEquals(ProcessingGate.State.READY, p.state(20));
        p.cancel();
        assertFalse(p.claim(20));
    }
    @Test void cancellationCannotUndoClaim() {
        var p = new ProcessingGate(0, 20);
        assertTrue(p.claim(20));
        p.cancel();
        assertEquals(ProcessingGate.State.CLAIMED, p.state(21));
    }
    @Test void progressClampsAtBothEnds() {
        var p = new ProcessingGate(100, 200);
        assertEquals(0, p.percent(0));
        assertEquals(50, p.percent(200));
        assertEquals(100, p.percent(1000));
    }
    @Test void rejectsInvalidDuration() {
        assertThrows(IllegalArgumentException.class, () -> new ProcessingGate(0, 0));
        assertThrows(IllegalArgumentException.class, () -> new ProcessingGate(0, 2401));
    }
}
