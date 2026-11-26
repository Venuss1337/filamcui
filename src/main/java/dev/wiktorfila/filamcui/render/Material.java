package dev.wiktorfila.filamcui.render;

import java.util.Objects;

/**
 * Composable surface parameters. Colors are sRGB ARGB and distances are GUI units.
 *
 * <p>{@code light} models a soft key light above the surface. It brightens the upper border and adds a thin
 * inner sheen below the top edge while dimming the lower border. It costs no extra pass.
 */
public record Material(Gradient fill, float opacity, float frost, float grain, Border border, Shadow shadow, float light) {
    public Material {
        Objects.requireNonNull(fill);
        Objects.requireNonNull(border);
        Objects.requireNonNull(shadow);
        requireUnit(opacity);
        requireUnit(frost);
        requireUnit(grain);
        requireUnit(light);
    }

    public Material(Gradient fill, float opacity, float frost, float grain, Border border, Shadow shadow) {
        this(fill, opacity, frost, grain, border, shadow, 0);
    }

    public static Material solid(int argb) {
        return new Material(Gradient.solid(argb), 1, 0, 0, Border.NONE, Shadow.NONE, 0);
    }

    public Material withOpacity(float opacity) {
        return new Material(fill, opacity, frost, grain, border, shadow, light);
    }

    public Material withFrost(float frost) {
        return new Material(fill, opacity, frost, grain, border, shadow, light);
    }

    public record Gradient(int start, int end, float degrees) {
        public Gradient {
            if (!Float.isFinite(degrees)) throw new IllegalArgumentException("Invalid angle");
        }

        public static Gradient solid(int color) { return new Gradient(color, color, 0); }
    }

    public record Border(float width, int color) {
        public static final Border NONE = new Border(0, 0);

        public Border {
            if (!(width >= 0 && Float.isFinite(width))) throw new IllegalArgumentException("Invalid border width");
        }
    }

    public record Shadow(float softness, float offsetX, float offsetY, int color) {
        public static final Shadow NONE = new Shadow(0, 0, 0, 0);

        public Shadow {
            if (!(softness >= 0 && Float.isFinite(softness))
                || !Float.isFinite(offsetX) || !Float.isFinite(offsetY)) {
                throw new IllegalArgumentException("Invalid shadow");
            }
        }
    }

    private static void requireUnit(float number) {
        if (!(number >= 0 && number <= 1)) throw new IllegalArgumentException("Expected a value in [0, 1]");
    }
}
