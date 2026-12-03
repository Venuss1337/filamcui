package dev.wiktorfila.filamcui.animation;

/**
 * The presentation clock and motion preference of one interface. Every interface root provides one, and animated
 * values read it when they are sampled, so they never need their own clock.
 */
public interface MotionContext {
    /** Seconds on the interface's {@link MotionClock}. Never decreases. */
    double now();

    /** True when motion should be reduced: values jump to their targets instead of animating. */
    boolean reducedMotion();

    /** A fixed context, for tests and for drawing outside an interface. */
    static MotionContext fixed(double now, boolean reducedMotion) {
        return new MotionContext() {
            @Override public double now() { return now; }
            @Override public boolean reducedMotion() { return reducedMotion; }
        };
    }
}
