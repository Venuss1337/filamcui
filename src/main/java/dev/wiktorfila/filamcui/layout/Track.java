package dev.wiktorfila.filamcui.layout;

/**
 * The size of one grid column or row.
 *
 * <ul>
 *   <li>{@link #fixed(float)}: exactly that many GUI units.</li>
 *   <li>{@link #auto()}: as large as the largest item that sits only in this track.</li>
 *   <li>{@link #flex(float)}: a share of the space left after fixed and automatic tracks, like CSS {@code fr}.
 *   {@link #flex(float, float)} adds a minimum, like {@code minmax(min, 1fr)}. When the grid's size on that axis
 *   is not limited, flexible tracks size like automatic ones.</li>
 * </ul>
 */
public record Track(Kind kind, float value, float minimum) {
    public enum Kind { FIXED, AUTO, FLEX }

    public Track {
        if (kind == null || !(value >= 0 && Float.isFinite(value)) || !(minimum >= 0 && Float.isFinite(minimum))) {
            throw new IllegalArgumentException("Invalid track");
        }
        if (kind == Kind.FLEX && value == 0) throw new IllegalArgumentException("Flexible tracks need a positive share");
    }

    public static Track fixed(float units) {
        return new Track(Kind.FIXED, units, 0);
    }

    public static Track auto() {
        return new Track(Kind.AUTO, 0, 0);
    }

    public static Track flex(float share) {
        return new Track(Kind.FLEX, share, 0);
    }

    public static Track flex(float share, float minimum) {
        return new Track(Kind.FLEX, share, minimum);
    }

    /** {@code count} flexible tracks of equal share, the most common grid. */
    public static Track[] equal(int count) {
        if (count < 1) throw new IllegalArgumentException("A grid needs at least one track");
        Track[] tracks = new Track[count];
        java.util.Arrays.fill(tracks, flex(1));
        return tracks;
    }
}
