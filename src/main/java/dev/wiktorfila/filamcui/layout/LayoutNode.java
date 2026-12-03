package dev.wiktorfila.filamcui.layout;

/**
 * What a layout algorithm needs from a child. Elements implement it, and tests implement it with plain objects,
 * so the algorithms in this package can be tested without Minecraft.
 *
 * <p>The protocol has two steps. {@link #measure} may be called several times with different constraints while the
 * parent works out its own size, and must not move anything. {@link #place} is called once per layout pass with the
 * final position and size, which always satisfy the constraints of the last measurement the parent relied on.
 */
public interface LayoutNode {
    LayoutProperties layoutProperties();

    /**
     * Returns the border-box size this node wants within the constraints. The result must lie within them.
     * Implementations should cache results, because flex and grid layouts measure children more than once.
     */
    Size measure(Constraints constraints);

    /**
     * Distance from the top of the border box to the first text baseline, for baseline alignment, measured as of
     * the last {@link #measure} call. NaN when the node has no text.
     */
    default float baseline() {
        return Float.NaN;
    }

    /**
     * True keeps this node at least as tall as it measures when a column runs short of space, as CSS's automatic
     * minimum height does. Text answers true, since squeezed lines would overlap whatever follows. Containers answer
     * false, so a scroll view nested in them can still be given less height than its content.
     */
    default boolean keepsContentHeight() {
        return false;
    }

    /** Positions the node. Coordinates are relative to the parent's border box. */
    void place(float x, float y, float width, float height);
}
