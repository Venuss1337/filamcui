package dev.wiktorfila.filamcui.layout;

import dev.wiktorfila.filamcui.geometry.Insets;

/**
 * The range of sizes a parent allows a child to take, in GUI units.
 *
 * <p>Maximums may be {@link Float#POSITIVE_INFINITY}, which means the parent does not limit that dimension, for
 * example the main axis of a scrolling list. Minimums are always finite. A dimension is <em>tight</em> when its
 * minimum equals its maximum: the child has no choice.
 *
 * <p>Percentage sizes resolve against the maximum the parent offers, so they only apply when that maximum is
 * finite. In practice the parent offers its content box, which makes {@code widthPercent(50)} mean half of the
 * parent's inner width.
 */
public record Constraints(float minWidth, float maxWidth, float minHeight, float maxHeight) {
    public static final float INFINITE = Float.POSITIVE_INFINITY;
    public static final Constraints UNBOUNDED = new Constraints(0, INFINITE, 0, INFINITE);

    public Constraints {
        if (!(minWidth >= 0 && Float.isFinite(minWidth) && maxWidth >= minWidth
            && minHeight >= 0 && Float.isFinite(minHeight) && maxHeight >= minHeight)) {
            throw new IllegalArgumentException("Invalid constraints: width " + minWidth + ".." + maxWidth
                + ", height " + minHeight + ".." + maxHeight);
        }
    }

    /** Exactly this size. */
    public static Constraints tight(float width, float height) {
        return new Constraints(width, width, height, height);
    }

    /** Anything from zero up to this size. */
    public static Constraints loose(float maxWidth, float maxHeight) {
        return new Constraints(0, maxWidth, 0, maxHeight);
    }

    public boolean hasBoundedWidth() {
        return maxWidth != INFINITE;
    }

    public boolean hasBoundedHeight() {
        return maxHeight != INFINITE;
    }

    public boolean hasTightWidth() {
        return minWidth == maxWidth;
    }

    public boolean hasTightHeight() {
        return minHeight == maxHeight;
    }

    public float clampWidth(float width) {
        return Math.clamp(width, minWidth, maxWidth);
    }

    public float clampHeight(float height) {
        return Math.clamp(height, minHeight, maxHeight);
    }

    public Size clamp(float width, float height) {
        return new Size(clampWidth(width), clampHeight(height));
    }

    /** The same constraints without minimums. */
    public Constraints loosen() {
        return new Constraints(0, maxWidth, 0, maxHeight);
    }

    /** The space left inside after removing padding or margins. Minimums shrink with the maximums. */
    public Constraints deflate(Insets insets) {
        float horizontal = insets.horizontal();
        float vertical = insets.vertical();
        float newMaxWidth = Math.max(0, maxWidth - horizontal);
        float newMaxHeight = Math.max(0, maxHeight - vertical);
        float newMinWidth = Math.min(Math.max(0, minWidth - horizontal), newMaxWidth);
        float newMinHeight = Math.min(Math.max(0, minHeight - vertical), newMaxHeight);
        return new Constraints(newMinWidth, newMaxWidth, newMinHeight, newMaxHeight);
    }

    /** Fixes the width to exactly {@code width}, keeping the height range. */
    public Constraints withTightWidth(float width) {
        return new Constraints(width, width, minHeight, Math.max(minHeight, maxHeight));
    }

    /** Fixes the height to exactly {@code height}, keeping the width range. */
    public Constraints withTightHeight(float height) {
        return new Constraints(minWidth, Math.max(minWidth, maxWidth), height, height);
    }

    /** Main-axis helpers let flex code read the same logic for rows and columns. */
    float minMain(Axis axis) {
        return axis == Axis.HORIZONTAL ? minWidth : minHeight;
    }

    float maxMain(Axis axis) {
        return axis == Axis.HORIZONTAL ? maxWidth : maxHeight;
    }

    float minCross(Axis axis) {
        return axis == Axis.HORIZONTAL ? minHeight : minWidth;
    }

    float maxCross(Axis axis) {
        return axis == Axis.HORIZONTAL ? maxHeight : maxWidth;
    }

    /** Builds constraints from main and cross ranges for the given axis. */
    static Constraints of(Axis axis, float minMain, float maxMain, float minCross, float maxCross) {
        return axis == Axis.HORIZONTAL
            ? new Constraints(minMain, maxMain, minCross, maxCross)
            : new Constraints(minCross, maxCross, minMain, maxMain);
    }
}
