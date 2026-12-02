package dev.wiktorfila.filamcui.components;

import java.util.List;
import java.util.Objects;

/**
 * Numbers for a chart, read by index from oldest to newest. Charts read a series every frame while painting, so a
 * series that changes, such as a {@link SampleBuffer}, shows live data without any notification.
 */
public interface Series {
    int size();

    float value(int index);

    static Series of(float... values) {
        float[] copy = values.clone();
        return new Series() {
            @Override public int size() { return copy.length; }
            @Override public float value(int index) { return copy[index]; }
        };
    }

    static Series of(List<? extends Number> values) {
        Objects.requireNonNull(values);
        return new Series() {
            @Override public int size() { return values.size(); }
            @Override public float value(int index) { return values.get(index).floatValue(); }
        };
    }

    /** The largest value, or 0 for an empty series. */
    default float max() {
        float max = 0;
        for (int i = 0; i < size(); i++) max = Math.max(max, value(i));
        return max;
    }

    /** The smallest value, or 0 for an empty series. */
    default float min() {
        if (size() == 0) return 0;
        float min = Float.POSITIVE_INFINITY;
        for (int i = 0; i < size(); i++) min = Math.min(min, value(i));
        return min;
    }
}
