package dev.wiktorfila.filamcui.animation;

/** Analytic damped scalar spring. Retargeting preserves both position and velocity. */
public final class Spring {
    private final double frequency;
    private final double dampingRatio;
    private double value;
    private double target;
    private double velocity;
    private double time;

    public Spring(double initial, double frequencyHz, double dampingRatio, double now) {
        if (!(frequencyHz >= 0.01 && frequencyHz <= 100 && dampingRatio > 0 && dampingRatio <= 10)
            || !Double.isFinite(initial) || !Double.isFinite(now)) {
            throw new IllegalArgumentException("Invalid spring settings");
        }
        this.frequency = 2 * Math.PI * frequencyHz;
        this.dampingRatio = dampingRatio;
        value = target = initial;
        time = now;
    }

    public void target(double next, double now, boolean reducedMotion) {
        if (!Double.isFinite(next)) {
            throw new IllegalArgumentException("Non-finite target");
        }
        advance(now, reducedMotion);
        target = next;
        if (reducedMotion) {
            settle();
        }
    }

    public double advance(double now, boolean reducedMotion) {
        if (reducedMotion) {
            settle();
        }
        if (!Double.isFinite(now) || now <= time) {
            return value;
        }
        double dt = now - time;
        time = now;
        if (!active()) {
            return value;
        }

        double displacement = value - target;
        double decay = dampingRatio * frequency;
        double discriminant = dampingRatio * dampingRatio - 1;
        double slowRate = dampingRatio > 1 ? frequency / (dampingRatio + Math.sqrt(discriminant)) : decay;
        if (slowRate * dt > 50) {
            settle();
            return value;
        }

        // Basis functions for x'' + 2*d*x' + w²*x = 0. Factored exponentials
        // avoid overflow even in overdamped springs with long sampling gaps.
        double cosine;
        double sine;
        if (discriminant < -1e-10) {
            double rate = frequency * Math.sqrt(-discriminant);
            double envelope = Math.exp(-decay * dt);
            cosine = envelope * Math.cos(rate * dt);
            sine = envelope * Math.sin(rate * dt) / rate;
        } else if (discriminant > 1e-10) {
            double rate = frequency * Math.sqrt(discriminant);
            double slow = Math.exp(-slowRate * dt);
            double fastFraction = Math.expm1(-2 * rate * dt);
            cosine = slow * (1 + fastFraction * 0.5);
            sine = slow * -fastFraction / (2 * rate);
        } else {
            cosine = Math.exp(-decay * dt);
            sine = cosine * dt;
        }
        value = target + displacement * cosine + (velocity + decay * displacement) * sine;
        velocity = velocity * cosine - (frequency * frequency * displacement + decay * velocity) * sine;
        if (Math.abs(value - target) < 1e-6 && Math.abs(velocity) < 1e-5) settle();
        return value;
    }

    /** Hold the value at the cancellation time and discard momentum. */
    public void cancel(double now) {
        target = advance(now, false);
        settle();
    }

    public boolean active() {
        return value != target || velocity != 0;
    }

    public double velocity() {
        return velocity;
    }

    private void settle() {
        value = target;
        velocity = 0;
    }
}
