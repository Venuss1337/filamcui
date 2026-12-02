package dev.wiktorfila.filamcui.text;

import dev.wiktorfila.filamcui.internal.TextLayout;
import java.util.Objects;

/**
 * A typeface at a size in GUI units, with tracking in ems. Metrics are in GUI units and require the render
 * thread. Measurements are independent of GUI scale, so layouts stay stable when the window changes.
 *
 * <p>Tracking adds {@code tracking * size} units between characters. Small capitals labels read better with a
 * little positive tracking (0.08 to 0.12) and large display figures with a little negative tracking.
 */
public record TextStyle(Typeface typeface, float size, float tracking) {
    public TextStyle {
        Objects.requireNonNull(typeface);
        if (!(size > 0 && size <= 256) || !Float.isFinite(tracking)) throw new IllegalArgumentException("Invalid text style");
    }

    public TextStyle withSize(float size) { return new TextStyle(typeface, size, tracking); }
    public TextStyle withTracking(float tracking) { return new TextStyle(typeface, size, tracking); }
    public TextStyle withTypeface(Typeface typeface) { return new TextStyle(typeface, size, tracking); }

    /** The distance between baselines of consecutive lines at a line-height multiplier, in GUI units. */
    public float lineHeight(float multiplier) { return size * multiplier; }

    public float width(CharSequence text) { return TextLayout.width(this, text); }
    /** Distance from the baseline to the top of capital letters. Use it to centre text optically. */
    public float capHeight() { return TextLayout.capHeight(this); }
    public float ascent() { return TextLayout.ascent(this); }
    public float descent() { return TextLayout.descent(this); }
    /**
     * False when a character is missing from the typeface. Missing characters are still drawn, with Minecraft's
     * font at the same cap height, so this only tells you the line will mix two fonts.
     */
    public boolean covers(CharSequence text) { return TextLayout.covers(this, text); }
}
