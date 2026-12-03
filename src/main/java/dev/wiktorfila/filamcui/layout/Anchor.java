package dev.wiktorfila.filamcui.layout;

/**
 * A point on a box, as fractions of its width and height: (0, 0) is the top left and (1, 1) the bottom right.
 * Absolute elements and overlays use anchors to attach one of their points to the same point of their parent.
 */
public record Anchor(float x, float y) {
    public static final Anchor TOP_LEFT = new Anchor(0, 0);
    public static final Anchor TOP = new Anchor(0.5f, 0);
    public static final Anchor TOP_RIGHT = new Anchor(1, 0);
    public static final Anchor LEFT = new Anchor(0, 0.5f);
    public static final Anchor CENTER = new Anchor(0.5f, 0.5f);
    public static final Anchor RIGHT = new Anchor(1, 0.5f);
    public static final Anchor BOTTOM_LEFT = new Anchor(0, 1);
    public static final Anchor BOTTOM = new Anchor(0.5f, 1);
    public static final Anchor BOTTOM_RIGHT = new Anchor(1, 1);

    public Anchor {
        if (!Float.isFinite(x) || !Float.isFinite(y)) throw new IllegalArgumentException("Anchors must be finite");
    }
}
