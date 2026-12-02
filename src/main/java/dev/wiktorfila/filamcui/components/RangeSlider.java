package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.MotionSpec;
import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.ui.CursorKind;
import dev.wiktorfila.filamcui.ui.KeyPress;
import dev.wiktorfila.filamcui.ui.PaintContext;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import dev.wiktorfila.filamcui.ui.StylePart;

/**
 * Picks a range with two thumbs, such as a level range or a time window. Clicking or dragging moves the nearer
 * thumb; the thumbs never cross. Left and Right adjust the low thumb, Up and Down the high one, while focused.
 */
public final class RangeSlider extends ValueControl<RangeSlider.Range, RangeSlider> {
    /** A closed range. {@code low} is never greater than {@code high}. */
    public record Range(float low, float high) {
        public Range {
            if (!Float.isFinite(low) || !Float.isFinite(high) || low > high) throw new IllegalArgumentException("Invalid range");
        }
    }

    private final StylePart fill = new StylePart(Slots.SLIDER_FILL);
    private final StylePart lowThumb = new StylePart(Slots.SLIDER_THUMB);
    private final StylePart highThumb = new StylePart(Slots.SLIDER_THUMB);
    private final AnimatedFloat shownLow = new AnimatedFloat(0, MotionSpec.INSTANT);
    private final AnimatedFloat shownHigh = new AnimatedFloat(1, MotionSpec.INSTANT);
    private final float min;
    private final float max;
    private float step;
    private int dragging;

    public RangeSlider(float min, float max) {
        super(new Range(min, max));
        if (!(max > min)) throw new IllegalArgumentException("The maximum must be greater than the minimum");
        this.min = min;
        this.max = max;
    }

    @Override
    protected Slot defaultSlot() {
        return Slots.SLIDER_TRACK;
    }

    public RangeSlider step(float size) {
        if (!(size >= 0 && Float.isFinite(size))) throw new IllegalArgumentException("Step must be non-negative");
        step = size;
        return this;
    }

    private float snap(float raw) {
        float value = Math.clamp(raw, min, max);
        if (step > 0) value = Math.clamp(min + Math.round((value - min) / step) * step, min, max);
        return value;
    }

    private float fraction(float value) {
        return (value - min) / (max - min);
    }

    @Override
    protected void valueShown(Range range, boolean first) {
        float low = fraction(range.low());
        float high = fraction(range.high());
        if (first || dragging != 0 || root() == null) {
            shownLow.snapTo(low);
            shownHigh.snapTo(high);
        } else {
            shownLow.setSpec(effectiveTheme().motion().quick());
            shownHigh.setSpec(effectiveTheme().motion().quick());
            shownLow.animateTo(low, root());
            shownHigh.animateTo(high, root());
        }
    }

    private float thumbSize() {
        Theme theme = effectiveTheme();
        return theme != null ? theme.sizes().sliderThumb() : 9;
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return constraints.clamp(120, thumbSize());
    }

    private float trackLeft() {
        return layoutProperties().padding().left() + thumbSize() / 2;
    }

    private float trackLength() {
        return Math.max(1, width() - layoutProperties().padding().horizontal() - thumbSize());
    }

    @Override
    protected CursorKind cursorKind() {
        return isDisabled() ? null : CursorKind.POINTER;
    }

    @Override
    protected boolean onPointerDown(PointerEvent event) {
        if (!event.isPrimary()) return false;
        Range range = value();
        float value = valueAt(event.x());
        // The nearer thumb moves. When they overlap, the direction of the click decides.
        float toLow = Math.abs(value - range.low());
        float toHigh = Math.abs(value - range.high());
        dragging = toLow < toHigh || toLow == toHigh && value < range.low() ? -1 : 1;
        apply(value);
        return true;
    }

    @Override
    protected void onPointerDrag(PointerEvent event) {
        if (dragging != 0) apply(valueAt(event.x()));
    }

    @Override
    protected void onPointerUp(PointerEvent event, boolean inside) {
        dragging = 0;
    }

    private float valueAt(float x) {
        return snap(min + Math.clamp((x - trackLeft()) / trackLength(), 0, 1) * (max - min));
    }

    private void apply(float value) {
        Range range = value();
        Range next = dragging < 0
            ? new Range(Math.min(value, range.high()), range.high())
            : new Range(range.low(), Math.max(value, range.low()));
        commit(next);
    }

    @Override
    protected boolean onKey(KeyPress key) {
        if (!isFocused()) return super.onKey(key);
        float unit = step > 0 ? step : (max - min) / 100f;
        Range range = value();
        Range next = switch (key.key()) {
            case KeyPress.KEY_LEFT -> new Range(snap(range.low() - unit), range.high());
            case KeyPress.KEY_RIGHT -> new Range(Math.min(snap(range.low() + unit), range.high()), range.high());
            case KeyPress.KEY_DOWN -> new Range(range.low(), Math.max(snap(range.high() - unit), range.low()));
            case KeyPress.KEY_UP -> new Range(range.low(), snap(range.high() + unit));
            default -> null;
        };
        if (next == null) return super.onKey(key);
        commit(next);
        return true;
    }

    @Override
    protected String narrationRole() {
        return "range slider";
    }

    @Override
    protected String narrationValue() {
        Range range = value();
        return range.low() + " to " + range.high();
    }

    @Override
    protected void paint(PaintContext context) {
        Theme theme = context.theme();
        int states = context.states();
        float trackHeight = theme.sizes().sliderTrack();
        float thumbSide = thumbSize();
        float left = context.x() + trackLeft();
        float length = trackLength();
        float centerY = context.centerY();
        float low = Math.clamp(shownLow.value(context), 0, 1);
        float high = Math.clamp(shownHigh.value(context), low, 1);

        mainStyle().update(theme, states, context);
        mainStyle().paintBox(context, new Rect(left - trackHeight / 2, centerY - trackHeight / 2, length + trackHeight, trackHeight));
        fill.update(theme, states, context);
        fill.paintBox(context, new Rect(left + length * low - trackHeight / 2, centerY - trackHeight / 2,
            length * (high - low) + trackHeight, trackHeight));
        lowThumb.update(theme, states, context);
        highThumb.update(theme, states, context);
        lowThumb.paintBox(context, new Rect(left + length * low - thumbSide / 2, centerY - thumbSide / 2, thumbSide, thumbSide));
        highThumb.paintBox(context, new Rect(left + length * high - thumbSide / 2, centerY - thumbSide / 2, thumbSide, thumbSide));
    }
}
