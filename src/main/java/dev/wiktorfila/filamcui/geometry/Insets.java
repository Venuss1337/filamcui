package dev.wiktorfila.filamcui.geometry;

/**
 * Distances from the four edges of a box, in GUI units. Used for padding and margins.
 *
 * <p>The four-argument factory follows the CSS shorthand order: top, right, bottom, left.
 */
public record Insets(float top, float right, float bottom, float left) {
    public static final Insets NONE = new Insets(0, 0, 0, 0);

    public Insets {
        if (!Float.isFinite(top) || !Float.isFinite(right) || !Float.isFinite(bottom) || !Float.isFinite(left)) {
            throw new IllegalArgumentException("Insets must be finite");
        }
    }

    /** The same distance on every edge. */
    public static Insets all(float amount) {
        return new Insets(amount, amount, amount, amount);
    }

    /** One distance above and below, another to the left and right. */
    public static Insets symmetric(float vertical, float horizontal) {
        return new Insets(vertical, horizontal, vertical, horizontal);
    }

    /** CSS order: top, right, bottom, left. */
    public static Insets of(float top, float right, float bottom, float left) {
        return new Insets(top, right, bottom, left);
    }

    /** Left plus right. */
    public float horizontal() {
        return left + right;
    }

    /** Top plus bottom. */
    public float vertical() {
        return top + bottom;
    }

    public Insets withTop(float value) {
        return new Insets(value, right, bottom, left);
    }

    public Insets withRight(float value) {
        return new Insets(top, value, bottom, left);
    }

    public Insets withBottom(float value) {
        return new Insets(top, right, value, left);
    }

    public Insets withLeft(float value) {
        return new Insets(top, right, bottom, value);
    }

    /** The rectangle left after removing these insets from {@code outer}. Never negative. */
    public Rect shrink(Rect outer) {
        float width = Math.max(0, outer.width() - horizontal());
        float height = Math.max(0, outer.height() - vertical());
        return new Rect(outer.x() + left, outer.y() + top, width, height);
    }
}
