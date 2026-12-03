package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.animation.Colors;
import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.ui.PaintContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Lines through series of values, oldest on the left, with optional filled areas: frame times, player counts,
 * memory. Several series share the scale. Points are spread evenly across the width.
 *
 * <pre>{@code
 * Ui.lineChart(frameTimes).unit("ms").height(80)
 * Ui.lineChart(received).series(sent, 0xFFF5B23D, false).max(100)
 * }</pre>
 *
 * <p>Lines are antialiased strokes with mitred joins; areas are filled down to the bottom. A series with fewer
 * than two values draws nothing. Without an explicit color the first series uses the accent.
 */
public final class LineChart extends Plot<LineChart> {
    private record Entry(Series series, Integer color, boolean area) {}

    private final List<Entry> entries = new ArrayList<>();
    private float lineWidth = 1.2f;
    // Coordinate buffers, reused while the point count stays the same.
    private float[] points = new float[0];

    public LineChart(Series series) {
        entries.add(new Entry(Objects.requireNonNull(series), null, true));
    }

    /** Adds another series in a color, optionally with a filled area. */
    public LineChart series(Series series, int color, boolean area) {
        entries.add(new Entry(Objects.requireNonNull(series), color, area));
        return this;
    }

    public LineChart lineWidth(float units) {
        lineWidth = units;
        return this;
    }

    @Override
    protected float dataMax() {
        float max = 0;
        for (Entry entry : entries) max = Math.max(max, entry.series().max());
        return max;
    }

    @Override
    protected void paintData(PaintContext context, Rect plot, float top) {
        for (Entry entry : entries) {
            Series series = entry.series();
            int count = series.size();
            if (count < 2) continue;
            if (points.length != count * 2) points = new float[count * 2];
            float step = plot.width() / (count - 1);
            for (int i = 0; i < count; i++) {
                points[i * 2] = plot.x() + i * step;
                float value = Math.max(0, series.value(i));
                points[i * 2 + 1] = plot.bottom() - Math.min(value / top, 1.05f) * plot.height();
            }
            int color = entry.color() != null ? entry.color() : context.theme().colors().accent();
            if (entry.area()) context.area(points, plot.bottom(), Colors.multiplyAlpha(color, 0.22f));
            context.polyline(points, lineWidth, color);
        }
    }

    @Override
    protected float valueAt(Rect plot, float x) {
        Series series = entries.getFirst().series();
        int count = series.size();
        if (count == 0) return Float.NaN;
        int index = count == 1 ? 0 : Math.round((x - plot.x()) / plot.width() * (count - 1));
        return series.value(Math.clamp(index, 0, count - 1));
    }
}
