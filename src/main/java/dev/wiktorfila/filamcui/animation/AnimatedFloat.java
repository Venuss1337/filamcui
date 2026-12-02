package dev.wiktorfila.filamcui.animation;

import java.util.Objects;

/**
 * A number that moves smoothly towards a target, for use in custom components.
 *
 * <pre>{@code
 * private final AnimatedFloat lift = new AnimatedFloat(0, Motion.QUICK);
 *
 * protected void paint(PaintContext context) {
 *     lift.animateTo(isHovered() ? 1 : 0, context);   // safe to call every frame
 *     float y = -2 * lift.value(context);
 * }
 * }</pre>
 *
 * <p>{@link #animateTo} retargets only when the target actually changes, so calling it every frame is cheap and
 * keeps momentum. With a spring, a new target keeps the current position and velocity. With a tween, a new
 * target starts a new tween from the current value. Under reduced motion the value jumps to its target.
 *
 * <p>Sampling allocates nothing.
 */
public final class AnimatedFloat {
    private MotionSpec spec;
    private float target;
    private float value;

    // Spring state, created only for spring specs.
    private Spring spring;
    private MotionSpec.SpringSpec springSpec;

    // Tween state.
    private float tweenFrom;
    private double tweenStart;
    private boolean tweening;

    public AnimatedFloat(float initial, MotionSpec spec) {
        if (!Float.isFinite(initial)) throw new IllegalArgumentException("Initial value must be finite");
        this.spec = Objects.requireNonNull(spec);
        this.target = initial;
        this.value = initial;
    }

    /** Changes how future retargets move. The current motion finishes with the previous spec. */
    public void setSpec(MotionSpec spec) {
        this.spec = Objects.requireNonNull(spec);
    }

    public float target() {
        return target;
    }

    public void animateTo(float next, MotionContext context) {
        animateTo(next, context.now(), context.reducedMotion());
    }

    public void animateTo(float next, double now, boolean reducedMotion) {
        if (!Float.isFinite(next)) throw new IllegalArgumentException("Target must be finite");
        if (next == target) return;
        float current = value(now, reducedMotion);
        target = next;
        if (reducedMotion || spec instanceof MotionSpec.Instant) {
            snapTo(next);
            return;
        }
        switch (spec) {
            case MotionSpec.SpringSpec springSettings -> {
                if (spring == null || !springSettings.equals(springSpec)) {
                    // A spring for a new spec starts at rest. The spec rarely changes mid-flight, and when it does
                    // the value still starts from where it is, so nothing jumps; only the speed changes.
                    spring = new Spring(current, springSettings.frequency(), springSettings.damping(), now);
                    springSpec = springSettings;
                }
                tweening = false;
                spring.target(next, now, false);
            }
            case MotionSpec.TweenSpec ignored -> {
                spring = null;
                tweenFrom = current;
                tweenStart = now;
                tweening = true;
            }
            case MotionSpec.Instant ignored -> snapTo(next);
        }
    }

    /** Places the value at {@code next} immediately, discarding any motion. */
    public void snapTo(float next) {
        if (!Float.isFinite(next)) throw new IllegalArgumentException("Value must be finite");
        target = next;
        value = next;
        tweening = false;
        spring = null;
    }

    public float value(MotionContext context) {
        return value(context.now(), context.reducedMotion());
    }

    public float value(double now, boolean reducedMotion) {
        if (reducedMotion && isAnimating()) snapTo(target);
        if (spring != null) {
            value = (float) spring.advance(now, false);
            if (!spring.active()) {
                value = target;
                spring = null;
            }
        } else if (tweening && spec instanceof MotionSpec.TweenSpec tween) {
            double elapsed = now - tweenStart;
            if (elapsed >= tween.seconds() || tween.seconds() == 0) {
                value = target;
                tweening = false;
            } else {
                double progress = tween.easing().apply(Math.max(0, elapsed) / tween.seconds());
                value = (float) (tweenFrom + (target - tweenFrom) * progress);
            }
        } else {
            tweening = false;
        }
        return value;
    }

    /** True while the value has not reached its target. Accurate as of the last {@link #value} call. */
    public boolean isAnimating() {
        return spring != null || tweening;
    }
}
