package dev.wiktorfila.filamcui.animation;

/** One presentation clock per interface. Time is in seconds and never runs backwards. */
public final class MotionClock {
    private static final long INTERRUPTION_NANOS = 250_000_000L;
    private boolean initialized;
    private boolean running;
    private long previous;
    private double time;

    /** Call once per frame. Pass false when hidden or unfocused. Long gaps are discarded. */
    public double tick(long nowNanos, boolean active) {
        if (!initialized) {
            initialized = true;
            previous = nowNanos;
        }
        long elapsed = nowNanos - previous;
        if (elapsed >= 0) {
            if (active && running && elapsed <= INTERRUPTION_NANOS) {
                time += elapsed * 1e-9;
            }
            previous = nowNanos;
        }
        running = active;
        return time;
    }
}
