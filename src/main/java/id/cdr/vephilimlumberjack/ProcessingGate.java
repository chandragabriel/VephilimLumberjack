package id.cdr.vephilimlumberjack;

/** Main-thread, one-shot processing completion shared by production stages. */
final class ProcessingGate {
    enum State { WAITING, READY, CLAIMED, CANCELLED }
    private final long start;
    private final int duration;
    private State state = State.WAITING;
    ProcessingGate(long start, int duration) {
        if (duration < 1 || duration > 2400) throw new IllegalArgumentException("Invalid processing duration");
        this.start = start;
        this.duration = duration;
    }
    State state(long tick) {
        if (state == State.WAITING && tick - start >= duration) state = State.READY;
        return state;
    }
    int percent(long tick) {
        return (int) (Math.max(0L, Math.min(duration, tick - start)) * 100L / duration);
    }
    boolean claim(long tick) {
        if (state(tick) != State.READY) return false;
        state = State.CLAIMED;
        return true;
    }
    void cancel() {
        if (state != State.CLAIMED) state = State.CANCELLED;
    }
}
