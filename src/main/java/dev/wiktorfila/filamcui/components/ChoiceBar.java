package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.Colors;
import dev.wiktorfila.filamcui.animation.MotionSpec;
import dev.wiktorfila.filamcui.geometry.Insets;
import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.render.Canvas;
import dev.wiktorfila.filamcui.style.InteractionState;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Style;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.text.TextStyle;
import dev.wiktorfila.filamcui.ui.CursorKind;
import dev.wiktorfila.filamcui.ui.KeyPress;
import dev.wiktorfila.filamcui.ui.PaintContext;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import dev.wiktorfila.filamcui.ui.StylePart;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * The shared implementation of {@link SegmentedControl} and {@link Tabs}: labelled options in a track, with one
 * selection indicator that glides between them.
 *
 * <p>The indicator's position is a spring over the option index, so it travels smoothly from any option to any
 * other and can be redirected mid-flight. Its width interpolates between neighbouring options, and it stretches
 * a little while the spring overshoots, which reads as momentum. Label colors blend by how close the indicator is.
 */
abstract class ChoiceBar<T, S extends ChoiceBar<T, S>> extends ValueControl<T, S> {
    private final List<T> options;
    private final List<String> labels = new ArrayList<>();
    private final StylePart indicator;
    private final StylePart segment;
    private final AnimatedFloat position = new AnimatedFloat(0, MotionSpec.INSTANT);
    private final boolean equalWidths;
    private float[] widths = new float[0];
    private float[] starts = new float[0];

    ChoiceBar(List<T> options, Function<? super T, String> labeler, Slot indicatorSlot, Slot segmentSlot, boolean equalWidths) {
        super(options.isEmpty() ? null : options.getFirst());
        if (options.isEmpty()) throw new IllegalArgumentException("Add at least one option");
        this.options = List.copyOf(options);
        for (T option : this.options) labels.add(Objects.requireNonNull(labeler.apply(option)));
        this.indicator = new StylePart(indicatorSlot);
        this.segment = new StylePart(segmentSlot);
        this.equalWidths = equalWidths;
        shrink(0);
    }

    protected abstract float barHeight(Theme theme);

    private int selectedIndex() {
        return Math.max(0, options.indexOf(value()));
    }

    @Override
    protected void valueShown(T value, boolean first) {
        int index = Math.max(0, options.indexOf(value));
        if (first || root() == null) position.snapTo(index);
        else {
            position.setSpec(effectiveTheme().motion().glide());
            position.animateTo(index, root());
        }
    }

    private TextStyle font(Theme theme) {
        Style style = segment.resolve(theme, 0);
        return style.fontOr(theme.font(TextRole.CAPTION_STRONG));
    }

    private float segmentPadding(Theme theme) {
        return segment.resolve(theme, 0).paddingOr(Insets.symmetric(0, 8)).left();
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        Theme theme = effectiveTheme();
        if (theme == null) return Size.ZERO;
        TextStyle font = font(theme);
        float padding = segmentPadding(theme);
        float widest = 0;
        float total = 0;
        for (String label : labels) {
            float width = font.width(label) + padding * 2;
            widest = Math.max(widest, width);
            total += width;
        }
        float natural = equalWidths ? widest * labels.size() : total;
        return constraints.clamp(natural, barHeight(theme));
    }

    /** Computes each option's width and start for the current size. */
    private void layoutSegments(Theme theme, float width) {
        int count = labels.size();
        if (widths.length != count) {
            widths = new float[count];
            starts = new float[count];
        }
        TextStyle font = font(theme);
        float padding = segmentPadding(theme);
        float natural = 0;
        for (int i = 0; i < count; i++) {
            widths[i] = equalWidths ? 0 : font.width(labels.get(i)) + padding * 2;
            natural += widths[i];
        }
        if (equalWidths) {
            for (int i = 0; i < count; i++) widths[i] = width / count;
        } else if (natural > 0) {
            // Extra room is shared in proportion, so a wide tab bar keeps its rhythm.
            float scale = width / natural;
            for (int i = 0; i < count; i++) widths[i] *= scale;
        }
        float x = 0;
        for (int i = 0; i < count; i++) {
            starts[i] = x;
            x += widths[i];
        }
    }

    private int indexAt(float x) {
        for (int i = 0; i < starts.length; i++) {
            if (x >= starts[i] && x < starts[i] + widths[i]) return i;
        }
        return -1;
    }

    @Override
    protected CursorKind cursorKind() {
        return isDisabled() ? null : CursorKind.POINTER;
    }

    @Override
    protected boolean onPointerDown(PointerEvent event) {
        return event.isPrimary();
    }

    @Override
    protected void onPointerUp(PointerEvent event, boolean inside) {
        if (!inside || isDisabled()) return;
        int index = indexAt(event.x() - layoutProperties().padding().left());
        if (index >= 0 && index != selectedIndex()) {
            playClickSound();
            commit(options.get(index));
        }
    }

    @Override
    protected boolean onKey(KeyPress key) {
        if (isFocused() && (key.isLeft() || key.isRight())) {
            int next = Math.floorMod(selectedIndex() + (key.isLeft() ? -1 : 1), options.size());
            commit(options.get(next));
            return true;
        }
        return super.onKey(key);
    }

    @Override
    protected String narrationValue() {
        return labels.get(selectedIndex()) + ", " + (selectedIndex() + 1) + " of " + labels.size();
    }

    @Override
    protected void paint(PaintContext context) {
        super.paint(context);
        Theme theme = context.theme();
        var padding = layoutProperties().padding();
        float left = context.x() + padding.left();
        float top = context.y() + padding.top();
        float innerWidth = context.width() - padding.horizontal();
        float innerHeight = context.height() - padding.vertical();
        layoutSegments(theme, innerWidth);

        // Indicator: interpolate position and width between the two options around the spring's value.
        float spring = position.value(context);
        float clamped = Math.clamp(spring, 0, labels.size() - 1);
        int low = (int) Math.floor(clamped);
        int high = Math.min(labels.size() - 1, low + 1);
        float fraction = clamped - low;
        float indicatorX = starts[low] + (starts[high] - starts[low]) * fraction;
        float indicatorWidth = widths[low] + (widths[high] - widths[low]) * fraction;
        float stretch = Math.min(6, Math.abs(spring - position.target()) * 10);
        float inset = Math.max(1, theme.shape().line() * 2);
        indicator.update(theme, states() & InteractionState.DISABLED.bit(), context);
        indicator.paintBox(context, new Rect(left + indicatorX + inset - stretch / 2, top + inset,
            Math.max(0, indicatorWidth - inset * 2 + stretch), Math.max(0, innerHeight - inset * 2)));

        TextStyle font = font(theme);
        float baseline = PaintContext.centeredBaseline(top, innerHeight, font);
        int hoveredIndex = isHovered() ? indexAt(pointerX() - padding.left()) : -1;
        boolean disabled = isDisabled();
        for (int i = 0; i < labels.size(); i++) {
            int states = disabled ? InteractionState.DISABLED.bit() : 0;
            if (i == hoveredIndex && i != selectedIndex()) states |= InteractionState.HOVERED.bit();
            int restColor = segment.resolve(theme, states).foregroundOr(theme.colors().textTertiary());
            int selectedColor = segment.resolve(theme, states | InteractionState.SELECTED.bit()).foregroundOr(theme.colors().text());
            // The label brightens as the indicator arrives, rather than switching at the end of the glide.
            float closeness = 1 - Math.min(1, Math.abs(spring - i));
            int color = Colors.interpolate(restColor, selectedColor, closeness);
            context.text(font, labels.get(i), left + starts[i] + widths[i] / 2, baseline, color, Canvas.Align.CENTER);
        }
    }
}
