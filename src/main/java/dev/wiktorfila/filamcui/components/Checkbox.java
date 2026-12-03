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
import dev.wiktorfila.filamcui.style.StyleSet;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.ui.CursorKind;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icons;
import dev.wiktorfila.filamcui.ui.KeyPress;
import dev.wiktorfila.filamcui.ui.PaintContext;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import dev.wiktorfila.filamcui.ui.StylePart;
import java.util.function.Consumer;

/**
 * A checkbox with an optional label. Clicking the label toggles it too.
 *
 * <p>{@link #indeterminate(boolean)} shows a dash for "some of these", as a parent of partly checked items does.
 * The next click checks it. The mark scales in on the quick spring.
 */
public final class Checkbox extends ValueControl<Boolean, Checkbox> {
    private final FlexLayout row = new FlexLayout(Axis.HORIZONTAL);
    private final StylePart box = new StylePart(Slots.CHECKBOX);
    private final AnimatedFloat mark = new AnimatedFloat(0, MotionSpec.INSTANT);
    private final Text label;
    private final BoxSpace boxSpace = new BoxSpace();
    private boolean indeterminate;

    public Checkbox(String text) {
        super(false);
        row.setAlignItems(Align.CENTER);
        row.setGap(5);
        addChild(boxSpace);
        if (text != null && !text.isEmpty()) {
            label = new Text(text);
            addChild(label);
        } else {
            label = null;
        }
        shrink(text == null || text.isEmpty() ? 0 : 1);
    }

    /** Edits the box's style. */
    public Checkbox boxStyle(Consumer<StyleSet.Builder> edit) {
        box.editOverride(edit);
        return this;
    }

    public Checkbox indeterminate(boolean value) {
        indeterminate = value;
        return this;
    }

    @Override
    protected void valueShown(Boolean checked, boolean first) {
        setState(InteractionState.CHECKED, checked || indeterminate);
        if (first || root() == null) mark.snapTo(checked ? 1 : 0);
        else {
            mark.setSpec(effectiveTheme().motion().quick());
            mark.animateTo(checked ? 1 : 0, root());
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
        if (inside && event.isPrimary()) flip();
    }

    @Override
    protected boolean onKey(KeyPress key) {
        if (key.isActivation() && isFocused()) {
            flip();
            return true;
        }
        return super.onKey(key);
    }

    private void flip() {
        if (isDisabled()) return;
        boolean next = indeterminate || !Boolean.TRUE.equals(value());
        indeterminate = false;
        playClickSound();
        commit(next);
        setState(InteractionState.CHECKED, next);
    }

    @Override
    protected String defaultLabel() {
        return label != null ? label.text() : null;
    }

    @Override
    protected String narrationRole() {
        return "checkbox";
    }

    @Override
    protected String narrationValue() {
        if (indeterminate) return "partly checked";
        return Boolean.TRUE.equals(value()) ? "checked" : "not checked";
    }

    @Override
    protected CursorKind cursorKind() {
        return isDisabled() ? null : CursorKind.POINTER;
    }

    /** Reserves the box's space in the row; the checkbox paints the box itself. */
    private final class BoxSpace extends Element<BoxSpace> {
        BoxSpace() {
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
            Checkbox owner = Checkbox.this;
            int states = owner.states();
            box.update(context.theme(), states, context);
            Rect rect = context.bounds();
            box.paintBox(context, rect);
            float shown = Math.clamp(mark.value(context), 0, 1);
            if (shown <= 0.01f && !indeterminate) return;
            int ink = box.foreground(context, context.theme().colors().onAccent());
            float size = rect.width() * (0.55f + 0.45f * shown);
            float x = rect.x() + (rect.width() - size) / 2;
            float y = rect.y() + (rect.height() - size) / 2;
            try (var fade = context.fade(indeterminate ? 1 : shown)) {
                context.icon(indeterminate ? Icons.MINUS : Icons.CHECK, x, y, size, ink);
            }
        }
    }
}
