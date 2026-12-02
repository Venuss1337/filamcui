package dev.wiktorfila.filamcui.animation;

/**
 * Maps normalized elapsed time, 0 to 1, to interpolation progress, usually also 0 to 1.
 *
 * <p>The cubic Bézier curves use the same control points as CSS {@code cubic-bezier()}: the curve starts at
 * (0, 0), ends at (1, 1), and (x1, y1) and (x2, y2) shape it. X is time and Y is progress.
 */
@FunctionalInterface
public interface Easing {
    Easing LINEAR = x -> x;
    /** Hermite smoothstep: gentle at both ends. */
    Easing SMOOTH = x -> x * x * (3 - 2 * x);
    /** Quick start, long gentle landing. The default for state changes. */
    Easing STANDARD = cubicBezier(0.2, 0, 0, 1);
    /** A strongly decelerating curve for arrivals. */
    Easing EASE_OUT = cubicBezier(0.16, 1, 0.3, 1);
    /** An accelerating curve for departures: content leaving the screen. */
    Easing EASE_IN = cubicBezier(0.4, 0, 1, 1);
    /** Symmetric acceleration and deceleration, for movement between two resting places. */
    Easing EASE_IN_OUT = cubicBezier(0.65, 0, 0.35, 1);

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
            // The curve is parametric in t, but callers give us x (time). Find the t whose x matches by
            // bisection: x(t) increases monotonically because x1 and x2 lie in [0, 1]. Twenty-four halvings
            // reach about 6e-8, below anything visible, with no risk of Newton's method diverging.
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

    /**
     * One coordinate of the cubic Bézier through 0, a, b and 1 at parameter t:
     * 3(1-t)²t·a + 3(1-t)t²·b + t³, factored to save multiplications.
     */
    private static double coordinate(double t, double a, double b) {
        double s = 1 - t;
        return t * (3 * s * (s * a + t * b) + t * t);
    }
}
