package dev.wiktorfila.filamcui.style;

import dev.wiktorfila.filamcui.animation.Colors;

/**
 * The semantic colors of a theme. Components ask for roles, such as "secondary text" or "accent", never for
 * literal colors, so changing a role changes every component that uses it.
 *
 * <h2>Roles</h2>
 * <ul>
 *   <li><b>Surfaces.</b> {@code backdrop} dims what is behind a screen or dialog. {@code surface} to
 *   {@code surfaceEnd} is the gradient of panels. {@code raised} to {@code raisedEnd} fills controls resting on a
 *   panel. {@code sunken} fills wells and tracks. {@code overlay} fills popovers, menus and tooltips, which float
 *   above everything and should be nearly opaque.</li>
 *   <li><b>Content.</b> Four emphasis levels of text and icons: {@code text}, {@code textSecondary},
 *   {@code textTertiary} and {@code textDisabled}.</li>
 *   <li><b>Lines.</b> {@code hairline} for separators, {@code border} for control outlines and
 *   {@code borderStrong} for panel rims.</li>
 *   <li><b>Accent.</b> {@code accent} marks the interactive and the selected. {@code accentStrong} fills "on"
 *   states such as a switch track, {@code onAccent} is text drawn on accent fills and {@code accentSoft} tints
 *   backgrounds.</li>
 *   <li><b>Status.</b> {@code success}, {@code warning} and {@code danger}. Always pair them with a label or
 *   icon: color alone must never carry meaning.</li>
 *   <li><b>Feedback.</b> {@code focusRing}, text {@code selection} and {@code shadow}.</li>
 * </ul>
 */
public final class ColorScheme {
    private final int backdrop, surface, surfaceEnd, raised, raisedEnd, sunken, overlay;
    private final int text, textSecondary, textTertiary, textDisabled;
    private final int hairline, border, borderStrong;
    private final int accent, accentStrong, onAccent, accentSoft;
    private final int success, warning, danger;
    private final int focusRing, selection, shadow;

    private ColorScheme(Builder b) {
        backdrop = b.backdrop; surface = b.surface; surfaceEnd = b.surfaceEnd; raised = b.raised; raisedEnd = b.raisedEnd;
        sunken = b.sunken; overlay = b.overlay;
        text = b.text; textSecondary = b.textSecondary; textTertiary = b.textTertiary; textDisabled = b.textDisabled;
        hairline = b.hairline; border = b.border; borderStrong = b.borderStrong;
        accent = b.accent; accentStrong = b.accentStrong; onAccent = b.onAccent; accentSoft = b.accentSoft;
        success = b.success; warning = b.warning; danger = b.danger;
        focusRing = b.focusRing; selection = b.selection; shadow = b.shadow;
    }

    public int backdrop() { return backdrop; }
    public int surface() { return surface; }
    public int surfaceEnd() { return surfaceEnd; }
    public int raised() { return raised; }
    public int raisedEnd() { return raisedEnd; }
    public int sunken() { return sunken; }
    public int overlay() { return overlay; }
    public int text() { return text; }
    public int textSecondary() { return textSecondary; }
    public int textTertiary() { return textTertiary; }
    public int textDisabled() { return textDisabled; }
    public int hairline() { return hairline; }
    public int border() { return border; }
    public int borderStrong() { return borderStrong; }
    public int accent() { return accent; }
    public int accentStrong() { return accentStrong; }
    public int onAccent() { return onAccent; }
    public int accentSoft() { return accentSoft; }
    public int success() { return success; }
    public int warning() { return warning; }
    public int danger() { return danger; }
    public int focusRing() { return focusRing; }
    public int selection() { return selection; }
    public int shadow() { return shadow; }

    /** The color of a {@link Tone}: accent, success, warning, danger or neutral text. */
    public int tone(Tone tone) {
        return switch (tone) {
            case NEUTRAL -> textSecondary;
            case ACCENT -> accent;
            case SUCCESS -> success;
            case WARNING -> warning;
            case DANGER -> danger;
        };
    }

    public Builder toBuilder() {
        Builder b = new Builder();
        b.backdrop = backdrop; b.surface = surface; b.surfaceEnd = surfaceEnd; b.raised = raised; b.raisedEnd = raisedEnd;
        b.sunken = sunken; b.overlay = overlay;
        b.text = text; b.textSecondary = textSecondary; b.textTertiary = textTertiary; b.textDisabled = textDisabled;
        b.hairline = hairline; b.border = border; b.borderStrong = borderStrong;
        b.accent = accent; b.accentStrong = accentStrong; b.onAccent = onAccent; b.accentSoft = accentSoft;
        b.success = success; b.warning = warning; b.danger = danger;
        b.focusRing = focusRing; b.selection = selection; b.shadow = shadow;
        return b;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Every role is a plain setter. {@link #accent(int)} also derives the other accent roles. */
    public static final class Builder {
        private int backdrop, surface, surfaceEnd, raised, raisedEnd, sunken, overlay;
        private int text, textSecondary, textTertiary, textDisabled;
        private int hairline, border, borderStrong;
        private int accent, accentStrong, onAccent, accentSoft;
        private int success, warning, danger;
        private int focusRing, selection, shadow;

        public Builder backdrop(int argb) { backdrop = argb; return this; }

        /** Panel gradient from top to bottom. */
        public Builder surface(int top, int bottom) { surface = top; surfaceEnd = bottom; return this; }

        /** Control gradient from top to bottom. */
        public Builder raised(int top, int bottom) { raised = top; raisedEnd = bottom; return this; }
        public Builder sunken(int argb) { sunken = argb; return this; }
        public Builder overlay(int argb) { overlay = argb; return this; }

        /** The four text emphasis levels, strongest first. */
        public Builder text(int primary, int secondary, int tertiary, int disabled) {
            text = primary;
            textSecondary = secondary;
            textTertiary = tertiary;
            textDisabled = disabled;
            return this;
        }

        public Builder lines(int hairlineColor, int borderColor, int strongBorderColor) {
            hairline = hairlineColor;
            border = borderColor;
            borderStrong = strongBorderColor;
            return this;
        }

        /**
         * Sets the accent and derives its companions: a deeper, slightly translucent {@code accentStrong} for "on"
         * fills, {@code onAccent} as white or near-black for contrast, a soft tint, the focus ring and the text
         * selection color. Call the individual setters afterwards to fine-tune.
         */
        public Builder accent(int argb) {
            accent = argb;
            accentStrong = Colors.withAlpha(Colors.darken(argb, 0.12), 0.92f);
            boolean lightAccent = Colors.luminance(argb) > 0.45;
            onAccent = lightAccent ? 0xFF10141B : 0xFFFFFFFF;
            accentSoft = Colors.withAlpha(argb, 0.2f);
            focusRing = Colors.withAlpha(argb, 0.75f);
            selection = Colors.withAlpha(argb, 0.35f);
            return this;
        }

        public Builder accentStrong(int argb) { accentStrong = argb; return this; }
        public Builder onAccent(int argb) { onAccent = argb; return this; }
        public Builder accentSoft(int argb) { accentSoft = argb; return this; }

        public Builder status(int successColor, int warningColor, int dangerColor) {
            success = successColor;
            warning = warningColor;
            danger = dangerColor;
            return this;
        }

        public Builder focusRing(int argb) { focusRing = argb; return this; }
        public Builder selection(int argb) { selection = argb; return this; }
        public Builder shadow(int argb) { shadow = argb; return this; }

        public ColorScheme build() {
            return new ColorScheme(this);
        }
    }
}
