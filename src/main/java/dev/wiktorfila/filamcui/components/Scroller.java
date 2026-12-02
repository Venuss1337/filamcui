package dev.wiktorfila.filamcui.components;

/**
 * Inertial scrolling along one axis, inherited from FilaScope. All distances are GUI units, times are seconds on
 * the interface clock.
 *
 * <h2>Model</h2>
 * Each wheel notch adds velocity, so fast wheel spins travel further than slow ones. Velocity decays exponentially
 * with friction {@code FRICTION} per second: after t seconds it is {@code v·e^(-FRICTION·t)}, and the distance
 * travelled in that time is the integral {@code v·(1 - e^(-FRICTION·t)) / FRICTION}. Using the closed form keeps
 * the motion identical at any frame rate.
 *
 * <p>Past either end, the position is pulled back with a stiff exponential return and overscroll is limited to
 * {@code MAX_OVERSCROLL}, which gives a soft edge instead of a hard stop. A wheel turn in the opposite direction
 * cancels the current momentum first, so reversing feels immediate.
 *
 * <p>Under reduced motion each notch moves a fixed distance with no momentum.
 */
final class Scroller {
    private static final double NOTCH_VELOCITY = 240;
    private static final double FRICTION = 5.2;
    private static final double RETURN = 16;
    private static final double MAX_OVERSCROLL = 28;
    private static final double MAX_VELOCITY = 2600;
    private static final double REDUCED_STEP = 24;

    private double position;
    private double velocity;
    private double target = Double.NaN;
    private double lastTime = Double.NaN;

    /** Applies wheel notches. Positive notches scroll towards the start (content moves down). */
    void wheel(double notches, double now, boolean reducedMotion) {
        if (notches == 0) return;
        advance(now, Double.MAX_VALUE, reducedMotion);
        target = Double.NaN;
        if (reducedMotion) {
            position -= notches * REDUCED_STEP;
            velocity = 0;
            return;
        }
        double impulse = -notches * NOTCH_VELOCITY;
        if (Math.signum(impulse) != Math.signum(velocity)) velocity = 0;
        velocity = Math.clamp(velocity + impulse, -MAX_VELOCITY, MAX_VELOCITY);
    }

    /** Glides to a position, as for programmatic scrolling and keyboard reveal. */
    void glideTo(double destination, double now, boolean reducedMotion) {
        advance(now, Double.MAX_VALUE, reducedMotion);
        velocity = 0;
        if (reducedMotion) {
            position = destination;
            target = Double.NaN;
        } else {
            target = destination;
        }
    }

    /** Places the content directly, as when dragging a scroll bar. */
    void place(double value, double now) {
        lastTime = now;
        position = value;
        velocity = 0;
        target = Double.NaN;
    }

    /**
     * Advances to {@code now} within [0, max] and returns the position. The position may briefly exceed the range
     * while overscrolling.
     */
    double advance(double now, double max, boolean reducedMotion) {
        max = Math.max(0, max);
        double dt = Double.isNaN(lastTime) ? 0 : Math.clamp(now - lastTime, 0, 0.1);
        lastTime = now;
        if (reducedMotion) {
            velocity = 0;
            if (!Double.isNaN(target)) position = target;
            target = Double.NaN;
            position = Math.clamp(position, 0, max);
            return position;
        }
        if (dt > 0) {
            if (!Double.isNaN(target)) {
                // A critically damped approach: the remaining distance shrinks by e^(-12·dt) each step.
                double clampedTarget = Math.clamp(target, 0, max);
                position = clampedTarget + (position - clampedTarget) * Math.exp(-12 * dt);
                if (Math.abs(position - clampedTarget) < 0.05) {
                    position = clampedTarget;
                    target = Double.NaN;
                }
            } else {
                position += velocity * (1 - Math.exp(-FRICTION * dt)) / FRICTION;
                velocity *= Math.exp(-FRICTION * dt);
            }
            double bound = Math.clamp(position, 0, max);
            if (position != bound) {
                double excess = Math.clamp(position - bound, -MAX_OVERSCROLL, MAX_OVERSCROLL);
                velocity *= Math.exp(-RETURN * 1.5 * dt);
                position = bound + excess * Math.exp(-RETURN * dt);
                if (Math.abs(position - bound) < 0.05) position = bound;
            }
            if (Math.abs(velocity) < 2) velocity = 0;
        }
        return position;
    }

    boolean isMoving() {
        return velocity != 0 || !Double.isNaN(target);
    }

    double position() {
        return position;
    }

    /** The position the scroller is heading to, for chaining programmatic scrolls. */
    double destination() {
        return Double.isNaN(target) ? position : target;
    }
}
