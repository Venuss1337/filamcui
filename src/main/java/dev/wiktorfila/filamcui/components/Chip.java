package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.Colors;
import dev.wiktorfila.filamcui.animation.MotionSpec;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.style.InteractionState;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.text.TextStyle;
import dev.wiktorfila.filamcui.ui.CursorKind;
import dev.wiktorfila.filamcui.ui.KeyPress;
import dev.wiktorfila.filamcui.ui.PaintContext;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import java.util.Objects;

/**
 * A compact on/off filter with a status dot, like FilaScope's HUD content chips. Use a row of chips for
 * multi-select filters; use a {@link SegmentedControl} when exactly one option applies.
 */
public final class Chip extends ValueControl<Boolean, Chip> {
    private final String label;
    private final AnimatedFloat on = new AnimatedFloat(0, MotionSpec.INSTANT);

    public Chip(String label) {
        super(false);
        this.label = Objects.requireNonNull(label);
        shrink(0);
    }

    @Override
    protected Slot defaultSlot() {
        return Slots.CHIP;
    }

    @Override
    protected void valueShown(Boolean value, boolean first) {
        setState(InteractionState.CHECKED, value);
        if (first || root() == null) on.snapTo(value ? 1 : 0);
        else {
            on.setSpec(effectiveTheme().motion().quick());
            on.animateTo(value ? 1 : 0, root());
        }
    }

    private TextStyle font(Theme theme) {
        return mainStyle().resolve(theme, states()).fontOr(theme.font(TextRole.CAPTION_STRONG));
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        Theme theme = effectiveTheme();
        if (theme == null) return Size.ZERO;
        float height = theme.sizes().controlSmall() - layoutProperties().padding().vertical();
        return constraints.clamp(6 + font(theme).width(label), Math.max(0, height));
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
        if (inside && !isDisabled()) {
            playClickSound();
            commit(!Boolean.TRUE.equals(value()));
        }
    }

    @Override
    protected boolean onKey(KeyPress key) {
        if (key.isActivation() && isFocused()) {
            commit(!Boolean.TRUE.equals(value()));
            return true;
        }
        return super.onKey(key);
    }

    @Override
    protected String defaultLabel() {
        return label;
    }

    @Override
    protected String narrationRole() {
        return "toggle";
    }

    @Override
    protected String narrationValue() {
        return Boolean.TRUE.equals(value()) ? "on" : "off";
    }

    @Override
    protected void paint(PaintContext context) {
        super.paint(context);
        Theme theme = context.theme();
        var padding = layoutProperties().padding();
        float left = context.x() + padding.left();
        float dot = 2.4f;
        float t = Math.clamp(on.value(context), 0, 1);
        context.roundedRectangle(left, context.centerY() - dot / 2, dot, dot, dot / 2,
            Colors.interpolate(theme.colors().textDisabled(), theme.colors().accent(), t));
        TextStyle font = font(theme);
        context.text(font, label, left + 6, PaintContext.centeredBaseline(context.y(), context.height(), font), context.contentColor());
    }
}
