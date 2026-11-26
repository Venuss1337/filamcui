package dev.wiktorfila.filamcui.text;

import java.util.Objects;
import net.minecraft.resources.Identifier;

/**
 * A TrueType font resource, such as {@code yourmod:font/body.ttf}. The library loads it on first use,
 * rasterizes glyphs for the current GUI scale and releases it on resource reload.
 *
 * <p>Glyphs are positioned with the font's advance widths and its legacy kern table. No OpenType shaping
 * runs, so bake features such as tabular figures into the character map when they are needed.
 */
public record Typeface(Identifier location) {
    public Typeface {
        Objects.requireNonNull(location);
    }

    public TextStyle at(float size) {
        return new TextStyle(this, size, 0);
    }
}
