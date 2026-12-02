package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.MotionSpec;
import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.FlexLayout;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.style.InteractionState;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.ui.CursorKind;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.KeyPress;
import dev.wiktorfila.filamcui.ui.PaintContext;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import dev.wiktorfila.filamcui.ui.StylePart;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Mutually exclusive options, one of which is selected. The group is one tab stop; the arrow keys move the
 * selection, as on every desktop platform.
 *
 * <pre>{@code
 * Ui.radioGroup(List.of(Difficulty.values()), Difficulty::displayName).bind(difficulty)
 * }</pre>
 *
 * <p>Options are laid out in a column by default; {@link #horizontal()} puts them in a row.
 */
public final class RadioGroup<T> extends ValueControl<T, RadioGroup<T>> {
    private final FlexLayout layout = new FlexLayout(Axis.VERTICAL);
    private final List<T> options;
    private final List<Option> rows = new ArrayList<>();
    private FlexLayout horizontalLayout;

    public RadioGroup(List<T> options, Function<? super T, String> labels) {
        super(options.isEmpty() ? null : options.getFirst());
        if (options.isEmpty()) throw new IllegalArgumentException("A radio group needs at least one option");
        this.options = List.copyOf(options);
        layout.setGap(5);
        layout.setAlignItems(Align.START);
        for (T option : this.options) {
            Option row = new Option(option, Objects.requireNonNull(labels.apply(option)));
            rows.add(row);
            addChild(row);
        }
    }

    public RadioGroup<T> horizontal() {
        FlexLayout row = new FlexLayout(Axis.HORIZONTAL);
        row.setGap(12);
        row.setAlignItems(Align.CENTER);
        row.setWrap(true);
        row.setCrossGap(4);
        horizontalLayout = row;
        markLayoutDirty();
        return this;
    }

    private FlexLayout activeLayout() {
        return horizontalLayout != null ? horizontalLayout : layout;
    }

    @Override
    protected void valueShown(T value, boolean first) {
        for (Option row : rows) row.setSelected(Objects.equals(row.option, value), first);
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return activeLayout().measure(children(), constraints);
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        activeLayout().arrange(children(), x, y, width, height);
    }

    @Override
    protected boolean onKey(KeyPress key) {
        if (isFocused() && (key.isUp() || key.isDown() || key.isLeft() || key.isRight())) {
            int index = Math.max(0, options.indexOf(value()));
            int step = key.isUp() || key.isLeft() ? -1 : 1;
            int next = Math.floorMod(index + step, options.size());
            commit(options.get(next));
            return true;
        }
        return super.onKey(key);
    }

    @Override
    protected String narrationRole() {
        return "radio group";
    }

    @Override
    protected String narrationValue() {
        T value = value();
        for (Option row : rows) if (Objects.equals(row.option, value)) return row.label.text();
        return null;
    }

    /** One option: a circle and a label. */
    private final class Option extends Element<Option> {
        private final T option;
        private final Text label;
        private final StylePart circle = new StylePart(Slots.RADIO);
        private final AnimatedFloat dot = new AnimatedFloat(0, MotionSpec.INSTANT);
        private final FlexLayout row = new FlexLayout(Axis.HORIZONTAL);

        Option(T option, String text) {
            this.option = option;
            this.label = new Text(text);
            row.setAlignItems(Align.CENTER);
            row.setGap(5);
            addChild(new Space());
            addChild(label);
        }

        void setSelected(boolean selected, boolean immediately) {
            setState(InteractionState.CHECKED, selected);
            if (immediately || root() == null) dot.snapTo(selected ? 1 : 0);
            else {
                dot.setSpec(effectiveTheme().motion().quick());
                dot.animateTo(selected ? 1 : 0, root());
            }
        }

        @Override
        protected Size measureContent(Constraints constraints) {
            return row.measure(children(), constraints);
        }

        @Override
        protected void arrangeContent(float x, float y, float width, float height) {
            row.arrange(children(), x, y, width, height);
        }

        @Override
        protected boolean onPointerDown(PointerEvent event) {
            return event.isPrimary();
        }

        @Override
        protected void onPointerUp(PointerEvent event, boolean inside) {
            if (inside && !isDisabled()) {
                playClickSound();
                commit(option);
                RadioGroup.this.requestFocus();
            }
        }

        @Override
        protected CursorKind cursorKind() {
            return isDisabled() ? null : CursorKind.POINTER;
        }

        /** The circle, painted by the option. */
        private final class Space extends Element<Space> {
            Space() {
                pointerTransparent(true);
                shrink(0);
            }

            @Override
            protected Size measureContent(Constraints constraints) {
                Theme theme = effectiveTheme();
                float side = theme != null ? theme.sizes().checkbox() : 9;
                return constraints.clamp(side, side);
            }

            @Override
            protected void paint(PaintContext context) {
                // The group's focus ring belongs on the selected option's circle.
                int states = Option.this.states();
                if (RadioGroup.this.isFocused() && InteractionState.FOCUSED.in(RadioGroup.this.states())
                    && InteractionState.CHECKED.in(states)) {
                    states |= InteractionState.FOCUSED.bit();
                }
                circle.update(context.theme(), states, context);
                Rect rect = context.bounds();
                circle.paintBox(context, rect);
                float shown = Math.clamp(dot.value(context), 0, 1);
                if (shown <= 0.01f) return;
                float size = rect.width() * 0.4f * shown;
                int ink = circle.foreground(context, context.theme().colors().onAccent());
                context.roundedRectangle(context.centerX() - size / 2, context.centerY() - size / 2, size, size, size / 2, ink);
            }
        }
    }
}
