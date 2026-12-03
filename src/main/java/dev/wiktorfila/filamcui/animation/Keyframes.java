package dev.wiktorfila.filamcui.animation;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * An immutable keyframe animation. Build one with {@link Animation#keyframes(double)}: the track starts at the
 * initial value at time zero, and each {@code to(time, value, easing)} adds a key reached at {@code time} seconds
 * with {@code easing} applied to the segment that leads to it.
 *
 * <p>Unlike {@link Timeline}, which also plays itself, keyframes only describe values. Use a {@link Playback} to
 * play them.
 */
public final class Keyframes implements Animation {
    private final double[] times;
    private final double[] values;
    private final Easing[] easings;

    private Keyframes(List<Double> times, List<Double> values, List<Easing> easings) {
        this.times = times.stream().mapToDouble(Double::doubleValue).toArray();
        this.values = values.stream().mapToDouble(Double::doubleValue).toArray();
        this.easings = easings.toArray(Easing[]::new);
    }

    @Override
    public double duration() {
        return times[times.length - 1];
    }

    @Override
    public double sample(double time) {
        if (time <= 0) return values[0];
        for (int i = 1; i < times.length; i++) {
            if (time <= times[i]) {
                double segment = times[i] - times[i - 1];
                double progress = segment == 0 ? 1 : (time - times[i - 1]) / segment;
                return values[i - 1] + (values[i] - values[i - 1]) * easings[i].apply(progress);
            }
        }
        return values[values.length - 1];
    }

    public static final class Builder {
        private final List<Double> times = new ArrayList<>();
        private final List<Double> values = new ArrayList<>();
        private final List<Easing> easings = new ArrayList<>();

        Builder(double initial) {
            if (!Double.isFinite(initial)) throw new IllegalArgumentException("Keyframe values must be finite");
            times.add(0.0);
            values.add(initial);
            easings.add(Easing.LINEAR);
        }

        /** Adds a key at {@code time} seconds. Times must increase. */
        public Builder to(double time, double value, Easing easing) {
            Objects.requireNonNull(easing);
            if (!Double.isFinite(time) || !Double.isFinite(value)) throw new IllegalArgumentException("Keyframes must be finite");
            if (time <= times.getLast()) throw new IllegalArgumentException("Keyframe times must increase");
            times.add(time);
            values.add(value);
            easings.add(easing);
            return this;
        }

        public Keyframes build() {
            if (times.size() < 2) throw new IllegalArgumentException("Keyframes need at least one key after the start");
            return new Keyframes(times, values, easings);
        }
    }
}
