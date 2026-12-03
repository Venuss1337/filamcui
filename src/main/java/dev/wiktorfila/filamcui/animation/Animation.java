package dev.wiktorfila.filamcui.animation;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * An authored animation: a number that changes over a known span of time. Animations are immutable
 * descriptions. A {@link Playback} runs one against an interface clock and sends its values to a property.
 *
 * <pre>{@code
 * Animation pulse = Animation.keyframes(1)
 *     .to(0.08, 1.06, Easing.EASE_OUT)
 *     .to(0.30, 1.00, Easing.STANDARD)
 *     .build();
 * Animation entrance = Animation.sequence(Animation.wait(0.1), Animation.tween(0, 1, 0.25, Easing.EASE_OUT));
 * element.play(pulse.repeat(3), element::scale);
 * }</pre>
 *
 * <p>Combinators: {@link #sequence} plays animations one after another, {@link #repeat} and
 * {@link #repeatForever} loop, {@link #reversed} plays backwards, {@link #alternating} goes back and forth and
 * {@link #delayed} waits first. To run several animations together, start several playbacks; see
 * {@link Playback#afterAll} to act when they have all finished.
 */
public interface Animation {
    /** Length in seconds. {@link Double#POSITIVE_INFINITY} for animations that repeat forever. */
    double duration();

    /** The value at {@code time} seconds after the start. Times outside [0, duration] clamp to the ends. */
    double sample(double time);

    /** A tween from one value to another. */
    static Animation tween(double from, double to, double seconds, Easing easing) {
        if (!(seconds >= 0 && Double.isFinite(seconds))) throw new IllegalArgumentException("Invalid duration");
        Objects.requireNonNull(easing);
        return new Animation() {
            @Override public double duration() { return seconds; }

            @Override
            public double sample(double time) {
                if (seconds == 0 || time >= seconds) return to;
                if (time <= 0) return from;
                return from + (to - from) * easing.apply(time / seconds);
            }
        };
    }

    /** Holds the previous value for a while. In a sequence it holds the value the previous step ended with. */
    static Animation wait(double seconds) {
        return new AnimationSteps.Wait(seconds);
    }

    /** Starts a keyframe track at {@code initial}. */
    static Keyframes.Builder keyframes(double initial) {
        return new Keyframes.Builder(initial);
    }

    /** Plays the animations one after another. */
    static Animation sequence(Animation... steps) {
        if (steps.length == 0) throw new IllegalArgumentException("A sequence needs at least one step");
        List<Animation> list = new ArrayList<>(List.of(steps));
        for (Animation step : list) {
            if (!Double.isFinite(step.duration())) throw new IllegalArgumentException("Only the last step may repeat forever");
        }
        return new AnimationSteps.Sequence(list);
    }

    /** Waits {@code seconds} at the first value, then plays. */
    default Animation delayed(double seconds) {
        if (!(seconds >= 0 && Double.isFinite(seconds))) throw new IllegalArgumentException("Invalid delay");
        Animation source = this;
        return new Animation() {
            @Override public double duration() { return seconds + source.duration(); }
            // Times before the delay ends map to negative times, which every animation clamps to its start.
            @Override public double sample(double time) { return source.sample(time - seconds); }
        };
    }

    default Animation reversed() {
        Animation source = this;
        if (!Double.isFinite(source.duration())) throw new IllegalArgumentException("Cannot reverse an endless animation");
        return new Animation() {
            @Override public double duration() { return source.duration(); }
            @Override public double sample(double time) { return source.sample(source.duration() - time); }
        };
    }

    /** Plays the animation {@code count} times in total. */
    default Animation repeat(int count) {
        if (count < 1) throw new IllegalArgumentException("Repeat count must be at least one");
        return new AnimationSteps.Repeat(this, count, false);
    }

    default Animation repeatForever() {
        return new AnimationSteps.Repeat(this, -1, false);
    }

    /** Forwards then backwards, {@code count} passes in total. Two passes make one round trip. */
    default Animation alternating(int count) {
        if (count < 1) throw new IllegalArgumentException("Repeat count must be at least one");
        return new AnimationSteps.Repeat(this, count, true);
    }

    default Animation alternatingForever() {
        return new AnimationSteps.Repeat(this, -1, true);
    }
}
