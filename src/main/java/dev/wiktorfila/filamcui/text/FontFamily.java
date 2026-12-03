package dev.wiktorfila.filamcui.text;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.resources.Identifier;

/**
 * A set of typefaces of one design in several weights. Asking for a weight the family lacks returns the closest
 * available one, heavier first when equally close, so a family can be as small as a single file.
 *
 * <p>FilaMCUI bundles Inter 4.1, the typeface FilaScope uses, under the SIL Open Font License:
 * <ul>
 *   <li>{@link #INTER}: Regular, Medium and SemiBold, for interface text up to about 14 units.</li>
 *   <li>{@link #INTER_DISPLAY}: Inter Display Light and Regular, drawn for large sizes with tighter spacing.</li>
 * </ul>
 * The bundled subsets cover Latin, Latin Extended-A, Greek and common symbols. Other scripts fall back to
 * Minecraft's font automatically.
 */
public final class FontFamily {
    public static final FontFamily INTER = builder()
        .weight(FontWeight.REGULAR, bundled("inter_regular"))
        .weight(FontWeight.MEDIUM, bundled("inter_medium"))
        .weight(FontWeight.SEMIBOLD, bundled("inter_semibold"))
        .build();

    public static final FontFamily INTER_DISPLAY = builder()
        .weight(FontWeight.LIGHT, bundled("inter_display_light"))
        .weight(FontWeight.REGULAR, bundled("inter_display_regular"))
        .build();

    /** Minecraft's own font for every weight. */
    public static final FontFamily MINECRAFT = builder().weight(FontWeight.REGULAR, Typeface.MINECRAFT).build();

    private final Map<FontWeight, Typeface> faces;

    private FontFamily(Map<FontWeight, Typeface> faces) {
        this.faces = faces;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** A family with one typeface for every weight. */
    public static FontFamily single(Typeface typeface) {
        return builder().weight(FontWeight.REGULAR, typeface).build();
    }

    public Typeface face(FontWeight weight) {
        Typeface exact = faces.get(weight);
        if (exact != null) return exact;
        FontWeight[] weights = FontWeight.values();
        for (int distance = 1; distance < weights.length; distance++) {
            int heavier = weight.ordinal() + distance;
            int lighter = weight.ordinal() - distance;
            if (heavier < weights.length && faces.containsKey(weights[heavier])) return faces.get(weights[heavier]);
            if (lighter >= 0 && faces.containsKey(weights[lighter])) return faces.get(weights[lighter]);
        }
        throw new IllegalStateException("Empty font family");
    }

    /** A text style in this family. */
    public TextStyle style(FontWeight weight, float size) {
        return face(weight).at(size);
    }

    private static Typeface bundled(String name) {
        return new Typeface(Identifier.fromNamespaceAndPath("filamcui", "font/" + name + ".ttf"));
    }

    public static final class Builder {
        private final EnumMap<FontWeight, Typeface> faces = new EnumMap<>(FontWeight.class);

        public Builder weight(FontWeight weight, Typeface typeface) {
            faces.put(Objects.requireNonNull(weight), Objects.requireNonNull(typeface));
            return this;
        }

        public FontFamily build() {
            if (faces.isEmpty()) throw new IllegalStateException("A font family needs at least one typeface");
            return new FontFamily(new EnumMap<>(faces));
        }
    }
}
