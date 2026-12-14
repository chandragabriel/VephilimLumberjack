package id.cdr.vephilimlumberjack;

import java.util.Objects;
import java.util.Random;

/** Pure deterministic timing engine; callers provide a monotonic server tick. */
public final class TimingEngine {
    public static final int CELLS = 31;
    public enum Stage { CHOPPING, CUTTING, CRAFTING }
    public enum Result { WAIT, GOOD, PERFECT, MISS, TIMEOUT, FINISHED }
    public enum Status { ACTIVE, SUCCESS, FAILED, CANCELLED }
    public record Rules(int durationTicks, int hitsRequired, int missTolerance,
                        int minimumClickTicks, int traverseMin, int traverseMax,
                        int goodRadius, int perfectRadius) {
        public Rules {
            if (durationTicks < 20 || durationTicks > 2400 || hitsRequired < 1 || hitsRequired > 20
                    || missTolerance < 0 || missTolerance > 10 || minimumClickTicks < 1 || minimumClickTicks > 40
                    || traverseMin < 10 || traverseMax > 120 || traverseMin > traverseMax
                    || goodRadius < 1 || goodRadius > 10 || perfectRadius < 0 || perfectRadius >= goodRadius)
                throw new IllegalArgumentException("Invalid timing rules");
        }
    }
    public record Frame(int pointer, int target, int goodRadius, int perfectRadius,
                        int hits, int perfectHits, int misses, long remainingTicks, Status status) {}
    private final Stage stage;
    private final Rules rules;
    private final Random random;
    private final long start;
    private long roundStart, lastClick, observedTick;
    private int target, traverse, hits, perfectHits, misses;
    private Status status = Status.ACTIVE;

    public TimingEngine(Stage stage, Rules rules, Random random, long start) {
        this.stage = Objects.requireNonNull(stage);
        this.rules = Objects.requireNonNull(rules);
        this.random = Objects.requireNonNull(random);
        this.start = start;
        this.observedTick = start;
        this.lastClick = start;
        nextRound(start);
    }
    public Stage stage() { return stage; }
    public Status status() { return status; }
    public Rules rules() { return rules; }

    private void nextRound(long tick) {
        int previous = target;
        int margin = rules.goodRadius() + 1;
        int count = CELLS - 2 * margin;
        int candidate = margin + random.nextInt(count);
        if (candidate == previous) candidate = margin + (candidate - margin + 1) % count;
        target = candidate;
        traverse = rules.traverseMin() + random.nextInt(rules.traverseMax() - rules.traverseMin() + 1);
        roundStart = tick;
    }
    private int pointer(long tick) {
        long elapsed = Math.max(0L, tick - roundStart);
        long phase = elapsed % (2L * traverse);
        long offset = phase <= traverse ? phase : 2L * traverse - phase;
        return (int) Math.round(offset * (CELLS - 1.0) / traverse);
    }
    public Frame frame(long tick) {
        advance(tick);
        return new Frame(pointer(observedTick), target, rules.goodRadius(), rules.perfectRadius(),
                hits, perfectHits, misses, Math.max(0L, rules.durationTicks() - (observedTick - start)), status);
    }
    public void advance(long tick) {
        observedTick = Math.max(observedTick, tick);
        if (status == Status.ACTIVE && observedTick - start >= rules.durationTicks()) status = Status.FAILED;
    }
    public Result click(long tick) {
        if (status != Status.ACTIVE) return Result.FINISHED;
        advance(tick);
        if (status != Status.ACTIVE) return Result.TIMEOUT;
        if (observedTick - lastClick < rules.minimumClickTicks()) return Result.WAIT;
        lastClick = observedTick;
        int distance = Math.abs(pointer(observedTick) - target);
        Result result;
        if (distance <= rules.perfectRadius()) {
            hits++;
            perfectHits++;
            result = Result.PERFECT;
        } else if (distance <= rules.goodRadius()) {
            hits++;
            result = Result.GOOD;
        } else {
            misses++;
            hits = 0;
            result = Result.MISS;
        }
        if (misses > rules.missTolerance()) status = Status.FAILED;
        else if (hits >= rules.hitsRequired()) status = Status.SUCCESS;
        else nextRound(observedTick);
        return result;
    }
    public void cancel() {
        if (status == Status.ACTIVE) status = Status.CANCELLED;
    }
}
