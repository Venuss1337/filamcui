package dev.wiktorfila.filamcui.layout;

/** The direction children flow in. A row is horizontal, a column is vertical. */
public enum Axis {
    HORIZONTAL,
    VERTICAL;

    public Axis cross() {
        return this == HORIZONTAL ? VERTICAL : HORIZONTAL;
    }

    /** The width for a horizontal axis, the height for a vertical one. */
    public float main(Size size) {
        return this == HORIZONTAL ? size.width() : size.height();
    }

    public float cross(Size size) {
        return this == HORIZONTAL ? size.height() : size.width();
    }
}
