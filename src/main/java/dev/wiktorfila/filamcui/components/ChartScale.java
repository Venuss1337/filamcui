package dev.wiktorfila.filamcui.components;

/**
 * Helpers shared by the charts: round axis maximums and tick spacing.
 *
 * <p>A "nice" number is 1, 2 or 5 times a power of ten. Axis maximums are rounded up to one, so grid lines fall on
 * readable values such as 20, 40, 60 instead of 17.3, 34.6.
 */
final class ChartScale {
    private ChartScale() {}

    /** The smallest nice number at or above {@code value}. */
    static float niceCeiling(float value) {
        if (!(value > 0) || !Float.isFinite(value)) return 1;
        double exponent = Math.floor(Math.log10(value));
        double base = Math.pow(10, exponent);
        double fraction = value / base;
        double nice = fraction <= 1 ? 1 : fraction <= 2 ? 2 : fraction <= 5 ? 5 : 10;
        return (float) (nice * base);
    }

    /** A nice tick step that divides {@code max} into about {@code ticks} parts. */
    static float tickStep(float max, int ticks) {
        return niceCeiling(max / Math.max(1, ticks));
    }

    /** Formats a tick label without a trailing ".0". */
    static String label(float value) {
        if (Math.abs(value - Math.round(value)) < 1e-3f) return Long.toString(Math.round(value));
        return String.format(java.util.Locale.ROOT, "%.1f", value);
    }
}
