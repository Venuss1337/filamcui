package dev.wiktorfila.filamcui.animation;

/**
 * Color helpers. Colors are sRGB ARGB integers such as {@code 0xFF6DA7EC}: alpha in the top byte, then red,
 * green and blue.
 *
 * <p>{@link #interpolate} blends in premultiplied, linear-light RGB, which is how light mixes physically. Blending
 * the sRGB values directly would make the midpoint between two colors too dark and give transparent fades a
 * grey fringe.
 */
public final class Colors {
    private Colors() {}

    /** The color with its alpha replaced: {@code alpha} is 0 (transparent) to 1 (opaque). */
    public static int withAlpha(int argb, float alpha) {
        int value = Math.round(Math.clamp(alpha, 0, 1) * 255);
        return value << 24 | (argb & 0xFFFFFF);
    }

    /** The color with its alpha multiplied by {@code factor}, clamped to opaque. */
    public static int multiplyAlpha(int argb, float factor) {
        int value = Math.round(Math.min(255, (argb >>> 24) * Math.max(0, factor)));
        return value << 24 | (argb & 0xFFFFFF);
    }

    /** Alpha as 0 to 1. */
    public static float alpha(int argb) {
        return (argb >>> 24) / 255f;
    }

    /** Relative luminance, 0 for black to 1 for white, as defined by WCAG. Ignores alpha. */
    public static double luminance(int argb) {
        return 0.2126 * decode(argb >>> 16 & 255) + 0.7152 * decode(argb >>> 8 & 255) + 0.0722 * decode(argb & 255);
    }

    /** WCAG contrast ratio between two opaque colors, from 1 (none) to 21 (black on white). */
    public static double contrast(int first, int second) {
        double a = luminance(first);
        double b = luminance(second);
        return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
    }

    /** Mixes towards white by {@code amount} (0 to 1) in linear light, keeping alpha. */
    public static int lighten(int argb, double amount) {
        return withAlphaBits(interpolate(argb | 0xFF000000, 0xFFFFFFFF, amount), argb >>> 24);
    }

    /** Mixes towards black by {@code amount} (0 to 1) in linear light, keeping alpha. */
    public static int darken(int argb, double amount) {
        return withAlphaBits(interpolate(argb | 0xFF000000, 0xFF000000, amount), argb >>> 24);
    }

    private static int withAlphaBits(int argb, int alpha) {
        return alpha << 24 | (argb & 0xFFFFFF);
    }

    /** Blends two colors. {@code progress} 0 gives {@code from}, 1 gives {@code to}; it is clamped to [0, 1]. */
    public static int interpolate(int from, int to, double progress) {
        double t = Math.clamp(progress, 0, 1);
        if (t == 0) return from;
        if (t == 1) return to;
        double a = (from >>> 24) / 255.0;
        double b = (to >>> 24) / 255.0;
        double alpha = a * (1 - t) + b * t;
        if (alpha == 0) return 0;
        return (int) Math.round(alpha * 255) << 24
            | channel(from, to, 16, a, b, t, alpha) << 16
            | channel(from, to, 8, a, b, t, alpha) << 8
            | channel(from, to, 0, a, b, t, alpha);
    }

    /**
     * One blended channel: each side's linear value is weighted by its alpha (premultiplied), the weighted sum
     * is divided by the blended alpha, then encoded back to sRGB.
     */
    private static int channel(int from, int to, int shift, double a, double b, double t, double alpha) {
        double linear = (decode(from >>> shift & 255) * a * (1 - t) + decode(to >>> shift & 255) * b * t) / alpha;
        double srgb = linear <= 0.0031308 ? linear * 12.92 : 1.055 * Math.pow(linear, 1 / 2.4) - 0.055;
        return (int) Math.round(srgb * 255);
    }

    /** Converts one 0 to 255 sRGB channel to linear light, 0 to 1. */
    private static double decode(int channel) {
        double srgb = channel / 255.0;
        return srgb <= 0.04045 ? srgb / 12.92 : Math.pow((srgb + 0.055) / 1.055, 2.4);
    }
}
