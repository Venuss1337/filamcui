package dev.wiktorfila.filamcui.animation;

import java.util.List;

/** The building blocks behind {@link Animation}'s combinators. Not public API: use the factory methods. */
final class AnimationSteps {
    private AnimationSteps() {}

    /** Waits, holding the previous step's last value. */
    static class Wait implements Animation {
        private final double seconds;

        Wait(double seconds) {
            if (!(seconds >= 0 && Double.isFinite(seconds))) throw new IllegalArgumentException("Invalid duration");
            this.seconds = seconds;
        }

        @Override public double duration() { return seconds; }

        /** NaN marks "no value of its own". A sequence replaces it with the previous value. */
        @Override public double sample(double time) { return Double.NaN; }
    }

    static final class Sequence implements Animation {
        private final List<Animation> steps;
        private final double duration;

        Sequence(List<Animation> steps) {
            this.steps = steps;
            double total = 0;
            for (Animation step : steps) total += step.duration();
            duration = total;
        }

        @Override public double duration() { return duration; }

        @Override
        public double sample(double time) {
            double start = 0;
            double previous = Double.NaN;
            for (int i = 0; i < steps.size(); i++) {
                Animation step = steps.get(i);
                boolean last = i == steps.size() - 1;
                double end = start + step.duration();
                if (time < end || last) {
                    double value = step.sample(time - start);
                    if (!Double.isNaN(value)) return value;
                    if (!Double.isNaN(previous)) return previous;
                    // A leading wait has no previous value. Use the start of the next step.
                    return i + 1 < steps.size() ? steps.get(i + 1).sample(0) : 0;
                }
                double ended = step.sample(step.duration());
                if (!Double.isNaN(ended)) previous = ended;
                start = end;
            }
            return previous;
        }
    }

    static final class Repeat implements Animation {
        private final Animation source;
        private final int count;
        private final boolean alternate;

        Repeat(Animation source, int count, boolean alternate) {
            if (!(source.duration() > 0 && Double.isFinite(source.duration()))) {
                throw new IllegalArgumentException("Only finite animations with a length can repeat");
            }
            this.source = source;
            this.count = count;
            this.alternate = alternate;
        }

        @Override
        public double duration() {
            return count < 0 ? Double.POSITIVE_INFINITY : source.duration() * count;
        }

        @Override
        public double sample(double time) {
            double length = source.duration();
            if (time <= 0) return source.sample(0);
            if (count > 0 && time >= duration()) {
                boolean endsBackwards = alternate && count % 2 == 0;
                return source.sample(endsBackwards ? 0 : length);
            }
            long pass = (long) Math.floor(time / length);
            double local = time - pass * length;
            boolean backwards = alternate && (pass & 1) == 1;
            return source.sample(backwards ? length - local : local);
        }
    }
}
