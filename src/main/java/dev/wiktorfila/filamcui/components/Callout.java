package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.animation.Colors;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.FlexLayout;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.style.Tone;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icon;
import dev.wiktorfila.filamcui.ui.Icons;
import java.util.Objects;

/**
 * Inline feedback inside a page: an icon, a title, a message and optional actions, tinted by tone. Use it for
 * information that stays relevant, such as "Profiling is off" or a save error. For brief confirmations use a
 * toast; for decisions use a dialog.
 */
public final class Callout extends Container<Callout> {
    private final FlexLayout row = new FlexLayout(Axis.HORIZONTAL);
    private final Flex body = new Flex(Axis.VERTICAL).gap(2);
    private final Tone tone;
    private Theme tonedFor;

    public Callout(Tone tone, String title, String message) {
        this.tone = Objects.requireNonNull(tone);
        row.setGap(7);
        row.setAlignItems(Align.START);
        if (title != null && !title.isEmpty()) body.add(new Text(title).role(TextRole.BODY_STRONG));
        if (message != null && !message.isEmpty()) body.add(new Text(message).role(TextRole.CAPTION).secondary());
        body.grow(1).shrink(1);
        addChild(new IconView(iconFor(tone)).tone(tone).margin(1, 0, 0, 0));
        addChild(body);
        setWantsFrames(true);
    }

    @Override
    protected Slot defaultSlot() {
        return Slots.CALLOUT;
    }

    private static Icon iconFor(Tone tone) {
        return switch (tone) {
            case SUCCESS -> Icons.SUCCESS;
            case WARNING -> Icons.WARNING;
            case DANGER -> Icons.ERROR;
            case NEUTRAL, ACCENT -> Icons.INFO;
        };
    }

    /** Adds action buttons below the message. */
    public Callout actions(Element<?>... buttons) {
        body.add(new Flex(Axis.HORIZONTAL).gap(6).add(buttons).margin(4, 0, 0, 0));
        return this;
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        // The tint comes from the theme's tone color, applied again whenever the theme changes.
        Theme theme = effectiveTheme();
        if (theme != null && tonedFor != theme && tone != Tone.NEUTRAL) {
            int color = theme.colors().tone(tone);
            style(s -> s.background(Colors.withAlpha(color, 0.12f)).borderColor(Colors.withAlpha(color, 0.38f)));
            tonedFor = theme;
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
}
