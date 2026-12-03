package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.animation.Colors;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.style.Tone;
import dev.wiktorfila.filamcui.text.TextStyle;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * A small label for a status or count: "Online", "Beta", "3". A {@link Tone} colors it: the tone at low opacity
 * fills it, a little stronger rims it, and its text takes the tone. The text always carries the meaning, so a
 * badge stays clear without color. {@code Ui.badge(() -> String.valueOf(unread))} updates live.
 */
public final class Badge extends Container<Badge> {
    private final Text text;
    private Tone tone = Tone.NEUTRAL;
    private Theme tonedFor;

    public Badge(String label) {
        this(new Text(label));
    }

    public Badge(Supplier<? extends CharSequence> label) {
        this(new Text(label));
    }

    private Badge(Text label) {
        text = label.singleLine();
        addChild(text);
        shrink(0);
        setWantsFrames(true);
    }

    @Override
    protected Slot defaultSlot() {
        return Slots.BADGE;
    }

    /** Sets the tone. It replaces the fill, border color and text color of the badge's style. */
    public Badge tone(Tone value) {
        tone = Objects.requireNonNull(value);
        tonedFor = null;
        return this;
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        // Tone colors come from the theme, so they are applied once per theme rather than fixed at creation.
        Theme theme = effectiveTheme();
        if (tone != Tone.NEUTRAL && theme != null && tonedFor != theme) {
            int color = theme.colors().tone(tone);
            style(s -> s.background(Colors.withAlpha(color, 0.16f)).borderColor(Colors.withAlpha(color, 0.45f)).foreground(color));
            tonedFor = theme;
        }
    }

    @Override
    protected String defaultLabel() {
        return text.text();
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        Size size = super.measureContent(constraints);
        Theme theme = effectiveTheme();
        if (theme == null) return size;
        TextStyle font = theme.font(TextRole.CAPTION_STRONG);
        // A single character becomes a circle, as counts usually are.
        float minimumWidth = font.size() * 1.25f - layoutProperties().padding().horizontal();
        return constraints.clamp(Math.max(size.width(), minimumWidth), size.height());
    }
}
