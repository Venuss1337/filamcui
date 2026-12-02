package dev.wiktorfila.filamcui.layout;

/**
 * How a row or column distributes leftover space along its flow. Leftover space exists only when no child grows
 * and the container is larger than its content.
 *
 * <ul>
 *   <li>{@link #START}, {@link #CENTER}, {@link #END}: packs children together at one place.</li>
 *   <li>{@link #SPACE_BETWEEN}: the first and last children touch the edges, the rest is shared between them.</li>
 *   <li>{@link #SPACE_AROUND}: every child gets equal space on both sides, so edges get half a gap.</li>
 *   <li>{@link #SPACE_EVENLY}: every gap, including the two edges, is equal.</li>
 * </ul>
 *
 * <p>Also used for {@code alignContent}, which distributes the lines of a wrapping container.
 */
public enum Justify {
    START,
    CENTER,
    END,
    SPACE_BETWEEN,
    SPACE_AROUND,
    SPACE_EVENLY,
    /** Only meaningful for {@code alignContent}: lines share the leftover cross space equally. Like START otherwise. */
    STRETCH;

    /**
     * Returns the offset before the first item. Writes the extra space added between consecutive items into
     * {@code between[0]}. A negative leftover (overflow) is never redistributed: items start at the start edge,
     * or are centred or end-aligned for CENTER and END, which matches CSS.
     */
    float distribute(float leftover, int count, float[] between) {
        between[0] = 0;
        if (count <= 0) return 0;
        if (leftover < 0) {
            return switch (this) {
                case CENTER -> leftover * 0.5f;
                case END -> leftover;
                default -> 0;
            };
        }
        return switch (this) {
            case START, STRETCH -> 0;
            case CENTER -> leftover * 0.5f;
            case END -> leftover;
            case SPACE_BETWEEN -> {
                // A single child has nothing to share space with, so it stays at the start, as in CSS.
                if (count > 1) between[0] = leftover / (count - 1);
                yield 0;
            }
            case SPACE_AROUND -> {
                float share = leftover / count;
                between[0] = share;
                yield share * 0.5f;
            }
            case SPACE_EVENLY -> {
                float share = leftover / (count + 1);
                between[0] = share;
                yield share;
            }
        };
    }
}
