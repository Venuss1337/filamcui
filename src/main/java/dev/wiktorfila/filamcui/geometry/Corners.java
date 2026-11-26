package dev.wiktorfila.filamcui.geometry;

/** Corner radii in clockwise order, starting at the top left. */
public record Corners(float topLeft, float topRight, float bottomRight, float bottomLeft) {
    public Corners {
        if (!(topLeft >= 0 && topRight >= 0 && bottomRight >= 0 && bottomLeft >= 0)
            || !Float.isFinite(Math.max(Math.max(topLeft, topRight), Math.max(bottomRight, bottomLeft)))) {
            throw new IllegalArgumentException("Invalid corner radii");
        }
    }

    public static Corners uniform(float radius) {
        return new Corners(radius, radius, radius, radius);
    }
}
