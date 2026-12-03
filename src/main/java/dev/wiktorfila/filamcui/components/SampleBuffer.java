package dev.wiktorfila.filamcui.components;

/**
 * A fixed-capacity history of samples for live charts. Adding beyond the capacity drops the oldest sample.
 * Memory is allocated once; adding and reading never allocate.
 *
 * <pre>{@code
 * SampleBuffer frameTimes = new SampleBuffer(240);
 * // each frame or tick, on the client thread:
 * frameTimes.add(lastFrameMilliseconds);
 * // in the interface:
 * Ui.lineChart(frameTimes)
 * }</pre>
 */
public final class SampleBuffer implements Series {
    private final float[] samples;
    private int start;
    private int size;

    public SampleBuffer(int capacity) {
        if (capacity < 1) throw new IllegalArgumentException("Capacity must be at least one");
        samples = new float[capacity];
    }

    public void add(float sample) {
        if (!Float.isFinite(sample)) throw new IllegalArgumentException("Samples must be finite");
        int index = (start + size) % samples.length;
        samples[index] = sample;
        if (size < samples.length) size++;
        else start = (start + 1) % samples.length;
    }

    public void clear() {
        start = 0;
        size = 0;
    }

    public int capacity() {
        return samples.length;
    }

    @Override
    public int size() {
        return size;
    }

    /** The sample at {@code index}, where 0 is the oldest kept sample. */
    @Override
    public float value(int index) {
        if (index < 0 || index >= size) throw new IndexOutOfBoundsException(index);
        return samples[(start + index) % samples.length];
    }

    /** The newest sample, or 0 when empty. */
    public float latest() {
        return size == 0 ? 0 : value(size - 1);
    }
}
