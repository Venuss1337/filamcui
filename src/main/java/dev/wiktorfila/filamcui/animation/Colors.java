package dev.wiktorfila.filamcui.animation;

/** Color interpolation in premultiplied, linear-light RGB. Inputs and output are sRGB ARGB. */
public final class Colors {
    private Colors() {}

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

    private static int channel(int from, int to, int shift, double a, double b, double t, double alpha) {
        double linear = (decode(from >>> shift & 255) * a * (1 - t) + decode(to >>> shift & 255) * b * t) / alpha;
        double srgb = linear <= 0.0031308 ? linear * 12.92 : 1.055 * Math.pow(linear, 1 / 2.4) - 0.055;
        return (int) Math.round(srgb * 255);
    }

    private static double decode(int channel) {
        double srgb = channel / 255.0;
        return srgb <= 0.04045 ? srgb / 12.92 : Math.pow((srgb + 0.055) / 1.055, 2.4);
    }
}
