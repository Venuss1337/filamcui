package dev.wiktorfila.filamcui.layout;

/**
 * A size along one axis: automatic, a fixed number of GUI units, or a percentage of the space the parent offers.
 *
 * <p>{@link #AUTO} lets the element size itself from its content and the container's rules.
 * {@link #percent(float)} takes a fraction of the parent's content box when that is known. When the parent does
 * not limit the axis, for example inside a scrolling list, a percentage behaves like {@link #AUTO}.
 */
public record Length(Kind kind, float value) {
    public enum Kind { AUTO, FIXED, PERCENT }

    public static final Length AUTO = new Length(Kind.AUTO, 0);

    public Length {
        if (kind == null || !Float.isFinite(value) || value < 0) {
            throw new IllegalArgumentException("Lengths must be finite and non-negative");
        }
    }

    /** A fixed size in GUI units. */
    public static Length fixed(float units) {
        return new Length(Kind.FIXED, units);
    }

    /** A percentage, 0 to 100 or more, of the space the parent offers. */
    public static Length percent(float percent) {
        return new Length(Kind.PERCENT, percent);
    }

    public boolean isAuto() {
        return kind == Kind.AUTO;
    }

    /**
     * The length in GUI units, or NaN when it cannot be resolved: AUTO, or a percentage of an unbounded space.
     */
    public float resolve(float basis) {
        return switch (kind) {
            case AUTO -> Float.NaN;
            case FIXED -> value;
            case PERCENT -> Float.isFinite(basis) ? basis * value / 100f : Float.NaN;
        };
    }

    @Override
    public String toString() {
        return switch (kind) {
            case AUTO -> "auto";
            case FIXED -> value + "u";
            case PERCENT -> value + "%";
        };
    }
}
