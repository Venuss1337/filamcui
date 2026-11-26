package dev.wiktorfila.filamcui.animation;

/** Maps normalized elapsed time to interpolation progress. */
@FunctionalInterface
public interface Easing {
    Easing LINEAR = x -> x;
    Easing SMOOTH = x -> x * x * (3 - 2 * x);
    Easing STANDARD = cubicBezier(0.2, 0, 0, 1);
    Easing EASE_OUT = cubicBezier(0.16, 1, 0.3, 1);

    double apply(double progress);

    static Easing cubicBezier(double x1, double y1, double x2, double y2) {
        if (!(x1 >= 0 && x1 <= 1 && x2 >= 0 && x2 <= 1)
            || !Double.isFinite(y1) || !Double.isFinite(y2)) {
            throw new IllegalArgumentException("Invalid Bézier control points");
        }
        return progress -> {
            if (progress <= 0 || progress >= 1) {
                return Math.clamp(progress, 0, 1);
            }
            double low = 0;
            double high = 1;
            for (int i = 0; i < 24; i++) {
                double middle = (low + high) * 0.5;
                if (coordinate(middle, x1, x2) < progress) {
                    low = middle;
                } else {
                    high = middle;
                }
            }
            return coordinate((low + high) * 0.5, y1, y2);
        };
    }

    private static double coordinate(double t, double a, double b) {
        double s = 1 - t;
        return t * (3 * s * (s * a + t * b) + t * t);
    }
}
