package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.MotionSpec;
import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.render.Canvas;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.text.TextStyle;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.PaintContext;
import dev.wiktorfila.filamcui.ui.StylePart;
import java.util.function.Function;

/**
 * The parts every chart shares: the plot well, the vertical scale, grid lines with labels, and the hover readout.
 * {@link LineChart} and {@link BarChart} draw the data.
 *
 * <h2>Scale</h2>
 * The top of the scale is a fixed {@link #max(float)}, or follows the data: the largest value rounded up to a nice
 * number. A following scale changes on the slow flow spring, so the chart does not jump when a spike arrives or
 * leaves. Values above the scale are clipped at the top, never rescaled silently; raw values always show in the
 * hover readout.
 *
 * <h2>Hover</h2>
 * Hovering shows a vertical hairline at the pointer and the value under it, immediately, without the tooltip
 * delay, as FilaScope's frame chart does.
 */
abstract class Plot<S extends Plot<S>> extends Element<S> {
    private final AnimatedFloat scale = new AnimatedFloat(1, MotionSpec.INSTANT);
    private float fixedMax = Float.NaN;
    private boolean grid = true;
    private boolean well = true;
    private boolean labels = true;
    private String unit = "";
    private Function<Float, String> format = ChartScale::label;
    private boolean scaleInitialized;
    private final StylePart wellStyle = new StylePart(Slots.WELL);
    private final StylePart readoutStyle = new StylePart(Slots.TOOLTIP);

    protected Plot() {
        setWantsFrames(true);
    }

    @Override
    protected Slot defaultSlot() {
        return null;
    }

    /** A fixed top of the scale. Without it the scale follows the data. */
    public S max(float value) {
        fixedMax = value;
        return self();
    }

    public S grid(boolean value) {
        grid = value;
        return self();
    }

    /** Draws the sunken plot area. On by default. */
    public S well(boolean value) {
        well = value;
        return self();
    }

    /** Shows scale labels on the right. On by default. */
    public S labels(boolean value) {
        labels = value;
        return self();
    }

    /** A unit shown under the scale labels, such as "ms". */
    public S unit(String value) {
        unit = value == null ? "" : value;
        return self();
    }

    /** Formats values in labels and the hover readout. */
    public S format(Function<Float, String> formatter) {
        format = formatter;
        return self();
    }

    protected String formatValue(float value) {
        return format.apply(value) + (unit.isEmpty() ? "" : " " + unit);
    }

    /** The largest value currently in the data, for a following scale. */
    protected abstract float dataMax();

    /** Draws the data into the plot rectangle, with {@code top} as the value at the top edge. */
    protected abstract void paintData(PaintContext context, Rect plot, float top);

    /** The value under a horizontal position in the plot, or NaN. */
    protected abstract float valueAt(Rect plot, float x);

    @Override
    protected void onFrame() {
        super.onFrame();
        if (root() == null) return;
        float target = Float.isNaN(fixedMax) ? ChartScale.niceCeiling(Math.max(dataMax(), 1e-3f)) : fixedMax;
        if (!scaleInitialized) {
            scale.snapTo(target);
            scaleInitialized = true;
        } else {
            scale.setSpec(effectiveTheme().motion().flow());
            scale.animateTo(target, root());
        }
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return constraints.clamp(160, 60);
    }

    private float gutter(Theme theme) {
        if (!labels) return 0;
        TextStyle font = theme.font(TextRole.CAPTION);
        return font.width(format.apply(Math.max(1, scale.target()))) + 6;
    }

    @Override
    protected void paint(PaintContext context) {
        super.paint(context);
        Theme theme = context.theme();
        float top = Math.max(1e-3f, scale.value(context));
        var padding = layoutProperties().padding();
        float left = context.x() + padding.left();
        float right = context.right() - padding.right() - gutter(theme);
        Rect plot = new Rect(left, context.y() + padding.top(), Math.max(1, right - left),
            Math.max(1, context.height() - padding.vertical()));

        if (well) {
            wellStyle.update(theme, 0, context);
            wellStyle.paintBox(context, plot);
        }
        Rect inner = well ? new Rect(plot.x() + 1, plot.y() + 3, plot.width() - 2, plot.height() - 4) : plot;

        if (grid) {
            TextStyle font = theme.font(TextRole.CAPTION);
            float step = ChartScale.tickStep(top, 3);
            for (float value = step; value <= top + 1e-4f; value += step) {
                float y = inner.bottom() - value / top * inner.height();
                context.rectangle(inner.x(), y, inner.width(), theme.shape().line(), theme.colors().hairline());
                if (labels) {
                    context.text(font, format.apply(value), context.right() - padding.right(), y + font.capHeight() / 2,
                        theme.colors().textTertiary(), Canvas.Align.RIGHT);
                }
            }
            if (labels && !unit.isEmpty()) {
                context.text(font, unit, context.right() - padding.right(), inner.bottom(), theme.colors().textDisabled(), Canvas.Align.RIGHT);
            }
        }

        try (var clip = context.clip(inner)) {
            paintData(context, inner, top);
        }

        if (isHovered()) {
            float pointer = context.x() + pointerX();
            if (pointer >= inner.x() && pointer < inner.right()) {
                context.rectangle(pointer, inner.y(), theme.shape().line(), inner.height(), theme.colors().borderStrong());
                float value = valueAt(inner, pointer);
                if (!Float.isNaN(value)) {
                    TextStyle font = theme.font(TextRole.CAPTION_STRONG);
                    String text = formatValue(value);
                    float width = font.width(text) + 8;
                    float boxX = Math.clamp(pointer + 4, inner.x(), inner.right() - width);
                    readoutStyle.update(theme, 0, context);
                    readoutStyle.paintBox(context, new Rect(boxX, inner.y() + 2, width, 11));
                    context.text(font, text, boxX + 4, inner.y() + 2 + (11 + font.capHeight()) / 2, theme.colors().text());
                }
            }
        }
    }
}
