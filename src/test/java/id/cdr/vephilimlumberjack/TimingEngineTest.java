package id.cdr.vephilimlumberjack;

import org.junit.jupiter.api.Test;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;
import static id.cdr.vephilimlumberjack.TimingEngine.*;

class TimingEngineTest {
    private static Rules rules(int misses) { return new Rules(300, 3, misses, 5, 30, 30, 4, 1); }
    private static TimingEngine engine(int misses) { return new TimingEngine(Stage.CHOPPING, rules(misses), new Random(42), 0); }
    private static long find(TimingEngine e, long start, int min, int max) {
        for (long t = start; t < start + 60; t++) {
            Frame f = e.frame(t);
            int distance = Math.abs(f.pointer() - f.target());
            if (distance >= min && distance <= max) return t;
        }
        throw new AssertionError("No target position");
    }
    @Test void pointerBouncesAtBothEnds() {
        var e = engine(0);
        assertEquals(0, e.frame(0).pointer());
        assertEquals(30, e.frame(30).pointer());
        assertEquals(0, e.frame(60).pointer());
    }
    @Test void perfectComboCompletesOnlyOnce() {
        var e = engine(0);
        long tick = 0;
        for (int i = 0; i < 3; i++) {
            tick = find(e, tick + 5, 0, 0);
            assertEquals(Result.PERFECT, e.click(tick));
        }
        assertEquals(Status.SUCCESS, e.status());
        assertEquals(3, e.frame(tick).perfectHits());
        assertEquals(Result.FINISHED, e.click(tick + 5));
        assertEquals(3, e.frame(tick + 5).hits());
    }
    @Test void goodIsDistinctFromPerfect() {
        var e = engine(0);
        long tick = find(e, 5, 2, 4);
        assertEquals(Result.GOOD, e.click(tick));
        assertEquals(1, e.frame(tick).hits());
        assertEquals(0, e.frame(tick).perfectHits());
    }
    @Test void defaultMissFails() {
        var e = engine(0);
        long tick = find(e, 5, 5, 30);
        assertEquals(Result.MISS, e.click(tick));
        assertEquals(Status.FAILED, e.status());
        assertEquals(Result.FINISHED, e.click(tick + 10));
    }
    @Test void toleratedMissResetsCombo() {
        var e = engine(1);
        long t = find(e, 5, 0, 1);
        e.click(t);
        t = find(e, t + 5, 5, 30);
        assertEquals(Result.MISS, e.click(t));
        assertEquals(Status.ACTIVE, e.status());
        assertEquals(0, e.frame(t).hits());
        assertEquals(1, e.frame(t).misses());
        t = find(e, t + 5, 5, 30);
        assertEquals(Result.MISS, e.click(t));
        assertEquals(Status.FAILED, e.status());
    }
    @Test void spamAndSameTickClicksAreIgnored() {
        var e = engine(0);
        assertEquals(Result.WAIT, e.click(0));
        assertEquals(Result.WAIT, e.click(4));
        long t = find(e, 5, 0, 1);
        e.click(t);
        assertEquals(Result.WAIT, e.click(t));
        assertEquals(Result.WAIT, e.click(t + 4));
        assertEquals(1, e.frame(t + 4).hits());
    }
    @Test void deadlineIsExclusive() {
        var e = engine(0);
        assertEquals(Status.ACTIVE, e.frame(299).status());
        assertEquals(Result.TIMEOUT, e.click(300));
        assertEquals(Status.FAILED, e.status());
        assertEquals(0, e.frame(300).remainingTicks());
    }
    @Test void idleTimeoutWithoutClick() {
        var e = engine(0);
        e.advance(300);
        assertEquals(Status.FAILED, e.status());
    }
    @Test void cancelIsTerminalAndIdempotent() {
        var e = engine(0);
        e.cancel(); e.cancel();
        assertEquals(Status.CANCELLED, e.status());
        assertEquals(Result.FINISHED, e.click(30));
    }
    @Test void targetsChangeAndStayInBounds() {
        var e = engine(0);
        int previous = e.frame(0).target();
        long t = find(e, 5, 0, 1);
        e.click(t);
        int target = e.frame(t).target();
        assertNotEquals(previous, target);
        assertTrue(target - 4 >= 0 && target + 4 < CELLS);
    }
    @Test void allStagesUseSameEngine() {
        for (Stage s : Stage.values()) {
            var e = new TimingEngine(s, rules(0), new Random(9), 100);
            assertEquals(s, e.stage());
            assertEquals(300, e.frame(100).remainingTicks());
        }
    }
    @Test void rejectsInvalidRules() {
        assertThrows(IllegalArgumentException.class, () -> new Rules(300, 3, 0, 0, 30, 30, 4, 1));
        assertThrows(IllegalArgumentException.class, () -> new Rules(300, 3, 0, 5, 36, 24, 4, 1));
        assertThrows(IllegalArgumentException.class, () -> new Rules(300, 3, 0, 5, 30, 30, 4, 4));
    }
    @Test void backwardTickCannotRewind() {
        var e = engine(0);
        Frame f = e.frame(15);
        assertEquals(f, e.frame(10));
    }
}
