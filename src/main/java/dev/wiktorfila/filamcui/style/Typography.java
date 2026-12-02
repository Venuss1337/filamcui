package dev.wiktorfila.filamcui.style;

import dev.wiktorfila.filamcui.text.FontFamily;
import dev.wiktorfila.filamcui.text.FontWeight;
import dev.wiktorfila.filamcui.text.TextStyle;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * A theme's type scale: a font for every {@link TextRole}, plus the line height used for wrapped text.
 *
 * <p>{@link #inter(float)} is FilaScope's scale, a dense desktop scale designed for GUI scales 2 to 4. Sizes are in
 * GUI units, where Minecraft's own text is 9 units per line. The {@code scale} argument multiplies every size;
 * 1.15 suits interfaces meant to be read from a distance.
 */
public final class Typography {
    private final Map<TextRole, TextStyle> styles;
    private final float lineHeight;

    private Typography(Map<TextRole, TextStyle> styles, float lineHeight) {
        this.styles = styles;
        this.lineHeight = lineHeight;
    }

    /** FilaScope's type scale in Inter and Inter Display, multiplied by {@code scale}. */
    public static Typography inter(float scale) {
        FontFamily text = FontFamily.INTER;
        FontFamily display = FontFamily.INTER_DISPLAY;
        return builder()
            .role(TextRole.DISPLAY, display.style(FontWeight.LIGHT, 30 * scale).withTracking(-0.025f))
            .role(TextRole.HEADLINE, display.style(FontWeight.REGULAR, 14 * scale).withTracking(-0.01f))
            .role(TextRole.TITLE, text.style(FontWeight.SEMIBOLD, 9.5f * scale).withTracking(-0.01f))
            .role(TextRole.HEADING, text.style(FontWeight.SEMIBOLD, 7.5f * scale))
            .role(TextRole.BODY, text.style(FontWeight.REGULAR, 6.5f * scale))
            .role(TextRole.BODY_STRONG, text.style(FontWeight.MEDIUM, 6.5f * scale))
            .role(TextRole.VALUE, text.style(FontWeight.MEDIUM, 7 * scale))
            .role(TextRole.CAPTION, text.style(FontWeight.REGULAR, 5.5f * scale))
            .role(TextRole.CAPTION_STRONG, text.style(FontWeight.MEDIUM, 5.5f * scale))
            .role(TextRole.LABEL, text.style(FontWeight.SEMIBOLD, 4.75f * scale).withTracking(0.1f))
            .lineHeight(1.4f)
            .build();
    }

    /**
     * Minecraft's own font at whole multiples of its native size, which keeps its pixels square. Body text is
     * vanilla size; titles and figures are doubled.
     */
    public static Typography minecraft() {
        TextStyle vanilla = FontFamily.MINECRAFT.style(FontWeight.REGULAR, 9);
        TextStyle doubled = vanilla.withSize(18);
        return builder()
            .role(TextRole.DISPLAY, vanilla.withSize(27))
            .role(TextRole.HEADLINE, doubled)
            .role(TextRole.TITLE, doubled)
            .role(TextRole.HEADING, vanilla)
            .role(TextRole.BODY, vanilla)
            .role(TextRole.BODY_STRONG, vanilla)
            .role(TextRole.VALUE, vanilla)
            .role(TextRole.CAPTION, vanilla)
            .role(TextRole.CAPTION_STRONG, vanilla)
            .role(TextRole.LABEL, vanilla)
            .lineHeight(1.15f)
            .build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public Builder toBuilder() {
        Builder builder = new Builder();
        builder.styles.putAll(styles);
        builder.lineHeight = lineHeight;
        return builder;
    }

    public TextStyle get(TextRole role) {
        return styles.get(role);
    }

    /** Distance between baselines of wrapped lines, as a multiple of the font size. */
    public float lineHeight() {
        return lineHeight;
    }

    public static final class Builder {
        private final EnumMap<TextRole, TextStyle> styles = new EnumMap<>(TextRole.class);
        private float lineHeight = 1.4f;

        public Builder role(TextRole role, TextStyle style) {
            styles.put(Objects.requireNonNull(role), Objects.requireNonNull(style));
            return this;
        }

        public Builder lineHeight(float multiplier) {
            if (!(multiplier >= 0.8f && multiplier <= 3)) throw new IllegalArgumentException("Unusual line height");
            lineHeight = multiplier;
            return this;
        }

        public Typography build() {
            for (TextRole role : TextRole.values()) {
                if (!styles.containsKey(role)) throw new IllegalStateException("Typography has no style for " + role);
            }
            return new Typography(new EnumMap<>(styles), lineHeight);
        }
    }
}
