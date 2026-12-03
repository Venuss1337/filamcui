package dev.wiktorfila.filamcui.layout;

/**
 * Whether an element takes part in its container's flow.
 *
 * <ul>
 *   <li>{@link #FLOW}: the container's layout (row, column, grid, stack) positions it. This is the default.</li>
 *   <li>{@link #ABSOLUTE}: taken out of the flow. It is positioned against the parent's padding box using its
 *   {@code left}, {@code top}, {@code right} and {@code bottom} offsets, or its {@code anchor}. It does not affect
 *   the parent's size or its siblings. It is still clipped and transformed with the parent.</li>
 * </ul>
 */
public enum Position {
    FLOW,
    ABSOLUTE
}
