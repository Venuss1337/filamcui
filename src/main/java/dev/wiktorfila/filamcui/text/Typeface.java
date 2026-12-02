package dev.wiktorfila.filamcui.text;

import java.util.Objects;
import net.minecraft.resources.Identifier;

/**
 * A TrueType font resource, such as {@code yourmod:font/body.ttf}. The library loads it on first use,
 * rasterizes glyphs for the current GUI scale and releases it on resource reload.
 *
 * <p>Glyphs are positioned with the font's advance widths and its legacy kern table. No OpenType shaping
 * runs, so bake features such as tabular figures into the character map when they are needed. The bundled
 * Inter faces in {@link FontFamily#INTER} already have tabular figures and kerning baked in.
 *
 * <p>Characters the font does not contain are drawn with Minecraft's own font, scaled to the same cap height and
 * placed on the same baseline, so they never disappear. {@link TextStyle#covers} reports whether that happens.
 *
 * <p>{@link #MINECRAFT} is a special typeface that draws everything with Minecraft's font. At size 9 it matches
 * vanilla text exactly; multiples of 9 keep its pixels crisp.
 */
public record Typeface(Identifier location) {
    /** Minecraft's built-in font, including resource-pack replacements of it. Size 9 is vanilla size. */
    public static final Typeface MINECRAFT = new Typeface(Identifier.withDefaultNamespace("default"));

    public Typeface {
        Objects.requireNonNull(location);
    }

    public TextStyle at(float size) {
        return new TextStyle(this, size, 0);
    }

    /** True for {@link #MINECRAFT}, which bypasses TrueType rendering. */
    public boolean isMinecraft() {
        return equals(MINECRAFT);
    }
}
