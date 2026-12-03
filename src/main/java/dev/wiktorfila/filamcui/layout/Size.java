package dev.wiktorfila.filamcui.layout;

/** A measured width and height in GUI units. Both are finite and non-negative. */
public record Size(float width, float height) {
    public static final Size ZERO = new Size(0, 0);

    public Size {
        if (!(width >= 0 && height >= 0 && Float.isFinite(width) && Float.isFinite(height))) {
            throw new IllegalArgumentException("Invalid size " + width + " x " + height);
        }
    }
}
