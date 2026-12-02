package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.ui.PaintContext;
import java.util.Objects;

/**
 * Vertical bars, one per value, oldest on the left, drawn in a single batch. Thin bars keep at least one device
 * pixel, so spikes never vanish however many values there are, which is how FilaScope's frame strip shows every
 * stutter.
 *
 * <pre>{@code
 * Ui.barChart(frameTimes).unit("ms").colors(value -> value > 33 ? stutterColor : normalColor)
 * }</pre>
 */
public final class BarChart extends Plot<BarChart> {
    private final Series series;
    private ValueColor colorForValue;
    private float gap = 0.5f;
    private float[] rectangles = new float[0];
    private int[] colors = new int[0];

    public BarChart(Series series) {
        this.series = Objects.requireNonNull(series);
    }

    /** Colors each bar from its value, for example amber above a threshold. */
    public BarChart colors(ValueColor function) {
        colorForValue = Objects.requireNonNull(function);
        return this;
    }

    /** Maps a value to an ARGB color. A primitive interface, so coloring thousands of bars does not box. */
    @FunctionalInterface
    public interface ValueColor {
        int color(float value);
    }

    /** Space between bars in GUI units. */
    public BarChart gap(float units) {
        gap = Math.max(0, units);
        return this;
    }

    @Override
    protected float dataMax() {
        return series.max();
    }

    @Override
    protected void paintData(PaintContext context, Rect plot, float top) {
        int count = series.size();
        if (count == 0) return;
        if (colors.length < count) {
            rectangles = new float[count * 4];
            colors = new int[count];
        }
        float slot = plot.width() / count;
        float barWidth = Math.max(0.1f, slot - (slot > gap * 3 ? gap : 0));
        int accent = context.theme().colors().accent();
        for (int i = 0; i < count; i++) {
            float value = Math.max(0, series.value(i));
            float height = Math.min(value / top, 1) * plot.height();
            rectangles[i * 4] = plot.x() + i * slot;
            rectangles[i * 4 + 1] = plot.bottom() - height;
            rectangles[i * 4 + 2] = barWidth;
            rectangles[i * 4 + 3] = height;
            colors[i] = colorForValue != null ? colorForValue.color(value) : accent;
        }
        context.rectangles(rectangles, colors, count);
    }

    @Override
    protected float valueAt(Rect plot, float x) {
        int count = series.size();
        if (count == 0) return Float.NaN;
        int index = (int) Math.floor((x - plot.x()) / plot.width() * count);
        return series.value(Math.clamp(index, 0, count - 1));
    }
}
