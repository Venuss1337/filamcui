package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.MotionSpec;
import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.style.InteractionState;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.StyleSet;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.ui.KeyPress;
import dev.wiktorfila.filamcui.ui.PaintContext;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import dev.wiktorfila.filamcui.ui.StylePart;
import java.util.function.Consumer;

/**
 * An on/off switch. Click it, or press Space or Enter while it is focused.
 *
 * <pre>{@code
 * Ui.toggle().bind(config::notifications, config::setNotifications)
 * }</pre>
 *
 * <p>The knob glides on the theme's glide spring and stretches slightly while pressed, which reads as a physical
 * switch. The track takes the accent color when on. Style the parts with {@link #style} (track) and
 * {@link #thumbStyle}.
 */
public final class Toggle extends ValueControl<Boolean, Toggle> {
    private final StylePart thumb = new StylePart(Slots.SWITCH_THUMB);
    private final AnimatedFloat position = new AnimatedFloat(0, MotionSpec.INSTANT);
    private final AnimatedFloat press = new AnimatedFloat(0, MotionSpec.INSTANT);

    public Toggle() {
        super(false);
        shrink(0);
    }

    @Override
    protected Slot defaultSlot() {
        return Slots.SWITCH_TRACK;
    }

    /** Edits the knob's style. */
    public Toggle thumbStyle(Consumer<StyleSet.Builder> edit) {
        thumb.editOverride(edit);
        return this;
    }

    @Override
    protected void valueShown(Boolean on, boolean first) {
        setState(InteractionState.CHECKED, on);
        if (first || root() == null) {
            position.snapTo(on ? 1 : 0);
        } else {
            position.setSpec(effectiveTheme().motion().glide());
            position.animateTo(on ? 1 : 0, root());
        }
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        Theme theme = effectiveTheme();
        float width = theme != null ? theme.sizes().switchWidth() : 20;
        float height = theme != null ? theme.sizes().switchHeight() : 11;
        return constraints.clamp(width, height);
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
        playClickSound();
        commit(!Boolean.TRUE.equals(value()));
    }

    @Override
    protected String narrationRole() {
        return "switch";
    }

    @Override
    protected String narrationValue() {
        return Boolean.TRUE.equals(value()) ? "on" : "off";
    }

    @Override
    protected void paint(PaintContext context) {
        super.paint(context);
        Theme theme = context.theme();
        press.setSpec(theme.motion().quick());
        press.animateTo(isPressed() ? 1 : 0, context);
        thumb.update(theme, context.states(), context);

        float inset = Math.max(1, context.height() * 0.1f);
        float knob = context.height() - inset * 2;
        float stretch = press.value(context) * knob * 0.18f;
        float travel = context.width() - knob - inset * 2;
        float t = position.value(context);
        // While pressed the knob widens towards the centre, so it stretches left when on and right when off.
        float x = context.x() + inset + travel * t - stretch * t;
        thumb.paintBox(context, new Rect(x, context.y() + inset, knob + stretch, knob));
    }
}
