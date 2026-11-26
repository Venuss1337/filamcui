package dev.wiktorfila.filamcui.geometry;

/** A half-open rectangle in GUI units. */
public record Rect(float x, float y, float width, float height) {
    public Rect {
        if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(x + width)
            || !Float.isFinite(y + height) || !(width >= 0 && height >= 0)) {
            throw new IllegalArgumentException("Invalid rectangle");
        }
    }

    public float right() { return x + width; }
    public float bottom() { return y + height; }
    public boolean empty() { return width == 0 || height == 0; }

    public Rect intersect(Rect other) {
        float left = Math.max(x, other.x);
        float top = Math.max(y, other.y);
        return new Rect(left, top, Math.max(0, Math.min(right(), other.right()) - left),
            Math.max(0, Math.min(bottom(), other.bottom()) - top));
    }

    public Rect expand(float amount) {
        return new Rect(x - amount, y - amount, width + 2 * amount, height + 2 * amount);
    }
}
