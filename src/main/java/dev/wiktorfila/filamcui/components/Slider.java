package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.MotionSpec;
import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.render.Canvas;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.StyleSet;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.ui.CursorKind;
import dev.wiktorfila.filamcui.ui.KeyPress;
import dev.wiktorfila.filamcui.ui.PaintContext;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import dev.wiktorfila.filamcui.ui.ScrollEvent;
import dev.wiktorfila.filamcui.ui.StylePart;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Picks a number from a range by dragging a thumb along a track.
 *
 * <pre>{@code
 * Ui.slider(0, 100).step(5).bind(volume).format(v -> Math.round(v) + "%")
 * }</pre>
 *
 * <ul>
 *   <li>Click anywhere on the track to jump there; drag to adjust. The thumb follows the pointer directly while
 *   dragging and glides when the value changes any other way.</li>
 *   <li>Arrow keys move by one step (one percent of the range when continuous), Page Up and Down by a tenth,
 *   Home and End to the ends. The wheel adjusts the value only while the slider is focused, so scrolling a page
 *   never changes a setting by accident.</li>
 *   <li>{@link #format} shows the value as text beside the track.</li>
 *   <li>Stepped sliders with few steps draw tick marks.</li>
 * </ul>
 */
public final class Slider extends ValueControl<Float, Slider> {
    private final StylePart fill = new StylePart(Slots.SLIDER_FILL);
    private final StylePart thumb = new StylePart(Slots.SLIDER_THUMB);
    private final AnimatedFloat shown = new AnimatedFloat(0, MotionSpec.INSTANT);
    private float min;
    private float max;
    private float step;
    private Function<Float, String> format;
    private boolean dragging;

    public Slider(float min, float max) {
        super(min);
        range(min, max);
    }

    @Override
    protected Slot defaultSlot() {
        return Slots.SLIDER_TRACK;
    }

    public Slider range(float minimum, float maximum) {
        requireFinite(minimum);
        requireFinite(maximum);
        if (!(maximum > minimum)) throw new IllegalArgumentException("The maximum must be greater than the minimum");
        min = minimum;
        max = maximum;
        return this;
    }

    /** Snaps values to multiples of {@code size} from the minimum. Zero, the default, is continuous. */
    public Slider step(float size) {
        if (!(size >= 0 && Float.isFinite(size))) throw new IllegalArgumentException("Step must be non-negative");
        step = size;
        return this;
    }

    /** Shows the value beside the track, formatted. */
    public Slider format(Function<Float, String> formatter) {
        format = formatter;
        markLayoutDirty();
        return this;
    }

    public Slider fillStyle(Consumer<StyleSet.Builder> edit) {
        fill.editOverride(edit);
        return this;
    }

    public Slider thumbStyle(Consumer<StyleSet.Builder> edit) {
        thumb.editOverride(edit);
        return this;
    }

    private float clampAndSnap(float raw) {
        float value = Math.clamp(raw, min, max);
        if (step > 0) value = Math.clamp(min + Math.round((value - min) / step) * step, min, max);
        return value;
    }

    private float fraction(float value) {
        return (value - min) / (max - min);
    }

    @Override
    protected void valueShown(Float value, boolean first) {
        float target = fraction(clampAndSnap(value == null ? min : value));
        if (first || dragging || root() == null) shown.snapTo(target);
        else {
            shown.setSpec(effectiveTheme().motion().quick());
            shown.animateTo(target, root());
        }
    }

    // Layout: the track fills the width; the value label, when shown, takes room on the right.

    private float labelWidth() {
        if (format == null) return 0;
        Theme theme = effectiveTheme();
        if (theme == null) return 0;
        var font = theme.font(TextRole.CAPTION_STRONG);
        // Reserve room for the widest of the two extremes, so the track does not shift as the value changes.
        float widest = Math.max(font.width(format.apply(min)), font.width(format.apply(max)));
        return widest + 6;
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        Theme theme = effectiveTheme();
        float height = theme != null ? Math.max(theme.sizes().sliderThumb(), theme.font(TextRole.CAPTION).size()) : 9;
        return constraints.clamp(120, height);
    }

    private float trackLeft() {
        float thumb = thumbSize();
        return layoutProperties().padding().left() + thumb / 2;
    }

    private float trackLength() {
        return Math.max(1, width() - layoutProperties().padding().horizontal() - thumbSize() - labelWidth());
    }

    private float thumbSize() {
        Theme theme = effectiveTheme();
        return theme != null ? theme.sizes().sliderThumb() : 9;
    }

    // Input

    @Override
    protected CursorKind cursorKind() {
        return isDisabled() ? null : CursorKind.POINTER;
    }

    @Override
    protected boolean onPointerDown(PointerEvent event) {
        if (!event.isPrimary()) return false;
        dragging = true;
        setFromPointer(event.x());
        return true;
    }

    @Override
    protected void onPointerDrag(PointerEvent event) {
        if (dragging) setFromPointer(event.x());
    }

    @Override
    protected void onPointerUp(PointerEvent event, boolean inside) {
        dragging = false;
    }

    private void setFromPointer(float x) {
        float fraction = Math.clamp((x - trackLeft()) / trackLength(), 0, 1);
        float value = clampAndSnap(min + fraction * (max - min));
        shown.snapTo(fraction(value));
        commit(value);
    }

    private float keyStep() {
        return step > 0 ? step : (max - min) / 100f;
    }

    @Override
    protected boolean onKey(KeyPress key) {
        if (!isFocused()) return super.onKey(key);
        float current = value() == null ? min : value();
        float next;
        switch (key.key()) {
            case KeyPress.KEY_LEFT, KeyPress.KEY_DOWN -> next = current - keyStep();
            case KeyPress.KEY_RIGHT, KeyPress.KEY_UP -> next = current + keyStep();
            case KeyPress.KEY_PAGE_DOWN -> next = current - Math.max(keyStep(), (max - min) / 10f);
            case KeyPress.KEY_PAGE_UP -> next = current + Math.max(keyStep(), (max - min) / 10f);
            case KeyPress.KEY_HOME -> next = min;
            case KeyPress.KEY_END -> next = max;
            default -> { return super.onKey(key); }
        }
        commit(clampAndSnap(next));
        return true;
    }

    @Override
    protected boolean onScroll(ScrollEvent event) {
        if (!isFocused() || event.deltaY() == 0) return false;
        float current = value() == null ? min : value();
        commit(clampAndSnap(current + (float) Math.signum(event.deltaY()) * keyStep()));
        return true;
    }

    @Override
    protected String narrationRole() {
        return "slider";
    }

    @Override
    protected String narrationValue() {
        Float value = value();
        if (value == null) return null;
        return format != null ? format.apply(value) : String.valueOf(Math.round(value * 100) / 100f);
    }

    // Painting

    @Override
    protected void paint(PaintContext context) {
        Theme theme = context.theme();
        int states = context.states();
        float trackHeight = theme.sizes().sliderTrack();
        float thumbSide = thumbSize();
        float left = context.x() + trackLeft();
        float length = trackLength();
        float centerY = context.centerY();
        float t = Math.clamp(shown.value(context), 0, 1);

        mainStyle().update(theme, states, context);
        mainStyle().paintBox(context, new Rect(left - trackHeight / 2, centerY - trackHeight / 2, length + trackHeight, trackHeight));
        fill.update(theme, states, context);
        float fillLength = length * t;
        if (fillLength > 0.01f) {
            fill.paintBox(context, new Rect(left - trackHeight / 2, centerY - trackHeight / 2, fillLength + trackHeight, trackHeight));
        }

        if (step > 0) {
            int steps = Math.round((max - min) / step);
            if (steps > 1 && steps <= 20) {
                int tick = theme.colors().textTertiary();
                for (int i = 1; i < steps; i++) {
                    float x = left + length * i / steps;
                    context.rectangle(x - 0.25f, centerY + trackHeight / 2 + 1.5f, 0.5f, 1.5f, tick);
                }
            }
        }

        thumb.update(theme, states, context);
        thumb.paintBox(context, new Rect(left + fillLength - thumbSide / 2, centerY - thumbSide / 2, thumbSide, thumbSide));

        if (format != null) {
            var font = theme.font(TextRole.CAPTION_STRONG);
            Float value = value();
            String text = format.apply(value == null ? min : value);
            float baseline = PaintContext.centeredBaseline(context.y(), context.height(), font);
            context.text(font, text, context.right() - layoutProperties().padding().right(), baseline,
                isDisabled() ? theme.colors().textDisabled() : theme.colors().textSecondary(),
                Canvas.Align.RIGHT);
        }
    }
}
