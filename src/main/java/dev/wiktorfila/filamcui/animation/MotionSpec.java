package dev.wiktorfila.filamcui.animation;

import java.util.Objects;

/**
 * How an animated value travels to a new target: a spring or a timed tween.
 *
 * <p>Springs suit interaction feedback and anything that may be retargeted mid-flight, because a retargeted spring
 * keeps its velocity and never jumps. Tweens suit authored transitions with a known length, such as a fade.
 *
 * <p>The {@link Motion} class holds FilaMCUI's named presets, and themes expose them so an application can make
 * all of its motion snappier or calmer at once.
 */
public sealed interface MotionSpec {
    /**
     * A damped spring. {@code frequency} in hertz sets the speed: higher is faster. {@code damping} is 1 for the
     * fastest motion without overshoot, below 1 for a little bounce and above 1 for a softer approach.
     */
    record SpringSpec(double frequency, double damping) implements MotionSpec {
        public SpringSpec {
            if (!(frequency >= 0.01 && frequency <= 100 && damping > 0 && damping <= 10)) {
                throw new IllegalArgumentException("Invalid spring");
            }
        }
    }

    /** A tween that lasts {@code seconds} and follows {@code easing}. */
    record TweenSpec(double seconds, Easing easing) implements MotionSpec {
        public TweenSpec {
            if (!(seconds >= 0 && Double.isFinite(seconds))) throw new IllegalArgumentException("Invalid duration");
            Objects.requireNonNull(easing);
        }
    }

    /** Changes take effect immediately. */
    record Instant() implements MotionSpec {}

    MotionSpec INSTANT = new Instant();

    static MotionSpec spring(double frequency, double damping) {
        return new SpringSpec(frequency, damping);
    }

    static MotionSpec tween(double seconds, Easing easing) {
        return new TweenSpec(seconds, easing);
    }
}
