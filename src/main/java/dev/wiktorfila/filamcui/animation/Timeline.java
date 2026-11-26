package dev.wiktorfila.filamcui.animation;

import java.util.List;
import java.util.Objects;

/** A scalar keyframe track driven by an interface's presentation clock. */
public final class Timeline {
    public record Keyframe(double time, double value, Easing easingFromPrevious) {
        public Keyframe {
            if (!Double.isFinite(time) || !Double.isFinite(value)) {
                throw new IllegalArgumentException("Non-finite keyframe");
            }
            Objects.requireNonNull(easingFromPrevious);
        }
    }

    private final List<Keyframe> keys;
    private final double duration;
    private double playhead;
    private double time;
    private double start;
    private int direction;

    public Timeline(List<Keyframe> keys) {
        this.keys = List.copyOf(keys);
        if (keys.size() < 2 || this.keys.getFirst().time() != 0) {
            throw new IllegalArgumentException("A track must start at zero and have two or more keys");
        }
        for (int i = 1; i < this.keys.size(); i++) {
            if (this.keys.get(i).time() <= this.keys.get(i - 1).time()) {
                throw new IllegalArgumentException("Keyframe times must increase");
            }
        }
        duration = this.keys.getLast().time();
    }

    /** Restart from the first key. Offset several tracks' delays to stagger them. */
    public void play(double now, double delay, boolean reducedMotion) {
        if (!Double.isFinite(now) || !Double.isFinite(delay) || delay < 0 || !Double.isFinite(now + delay)) {
            throw new IllegalArgumentException("Invalid timing");
        }
        time = now;
        start = now + delay;
        playhead = reducedMotion ? duration : 0;
        direction = reducedMotion ? 0 : 1;
    }

    public void reverse(double now, boolean reducedMotion) {
        boolean wasReversing = direction < 0;
        sample(now, false);
        direction = wasReversing || playhead == 0 ? 1 : -1;
        start = time;
        sample(now, reducedMotion);
    }

    public void cancel(double now) {
        sample(now, false);
        direction = 0;
    }

    public boolean active() {
        return direction != 0;
    }

    public double sample(double now, boolean reducedMotion) {
        if (direction != 0) {
            if (reducedMotion) {
                playhead = direction > 0 ? duration : 0;
                direction = 0;
            } else if (Double.isFinite(now) && now > time) {
                playhead = Math.clamp(playhead + direction * Math.max(0, now - Math.max(start, time)), 0, duration);
                if (direction > 0 && playhead == duration || direction < 0 && playhead == 0) {
                    direction = 0;
                }
            }
        }
        if (Double.isFinite(now) && now > time) {
            time = now;
        }
        for (int i = 1; i < keys.size(); i++) {
            Keyframe next = keys.get(i);
            if (playhead <= next.time()) {
                Keyframe previous = keys.get(i - 1);
                double progress = (playhead - previous.time()) / (next.time() - previous.time());
                return Math.fma(next.value() - previous.value(), next.easingFromPrevious().apply(progress), previous.value());
            }
        }
        return keys.getLast().value();
    }
}
