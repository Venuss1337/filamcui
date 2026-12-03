package dev.wiktorfila.filamcui.style;

/**
 * A theme's spacing scale in GUI units, from the gap inside a chip ({@code xxs}) to the margin of a page
 * ({@code xxl}). Using the scale instead of arbitrary numbers keeps rhythm consistent, and a denser theme can
 * tighten every interface at once.
 */
public record Spacing(float xxs, float xs, float sm, float md, float lg, float xl, float xxl) {
    public static final Spacing DEFAULT = new Spacing(2, 4, 6, 8, 12, 16, 24);
    public static final Spacing COMPACT = new Spacing(1.5f, 3, 4, 6, 9, 12, 18);
    public static final Spacing ROOMY = new Spacing(3, 5, 8, 10, 14, 20, 30);

    public Spacing {
        float[] values = {xxs, xs, sm, md, lg, xl, xxl};
        for (int i = 0; i < values.length; i++) {
            if (!(values[i] >= 0 && Float.isFinite(values[i]))) throw new IllegalArgumentException("Invalid spacing");
            if (i > 0 && values[i] < values[i - 1]) throw new IllegalArgumentException("Spacing steps must increase");
        }
    }
}
