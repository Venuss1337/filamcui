package dev.wiktorfila.filamcui.text;

import dev.wiktorfila.filamcui.internal.TextLayout;
import java.util.Objects;

/**
 * A typeface at a size in GUI units, with tracking in ems. Metrics are in GUI units and require the render
 * thread. Measurements are independent of GUI scale, so layouts stay stable when the window changes.
 */
public record TextStyle(Typeface typeface, float size, float tracking) {
    public TextStyle {
        Objects.requireNonNull(typeface);
        if (!(size > 0 && size <= 256) || !Float.isFinite(tracking)) throw new IllegalArgumentException("Invalid text style");
    }

    public TextStyle withSize(float size) { return new TextStyle(typeface, size, tracking); }
    public TextStyle withTracking(float tracking) { return new TextStyle(typeface, size, tracking); }

    public float width(CharSequence text) { return TextLayout.width(this, text); }
    /** Distance from the baseline to the top of capital letters. Use it to centre text optically. */
    public float capHeight() { return TextLayout.capHeight(this); }
    public float ascent() { return TextLayout.ascent(this); }
    public float descent() { return TextLayout.descent(this); }
    /** False when a code point is missing from the typeface. Such text is drawn with Minecraft's font. */
    public boolean covers(CharSequence text) { return TextLayout.covers(this, text); }
}
