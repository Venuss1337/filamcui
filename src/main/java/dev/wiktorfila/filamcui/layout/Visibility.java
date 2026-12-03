package dev.wiktorfila.filamcui.layout;

/**
 * Whether an element is shown and whether it takes up space.
 *
 * <ul>
 *   <li>{@link #VISIBLE}: laid out, drawn and interactive.</li>
 *   <li>{@link #HIDDEN}: laid out and keeps its space, but is not drawn and does not receive input.</li>
 *   <li>{@link #GONE}: removed from layout, drawing and input, as if it were not in the tree.</li>
 * </ul>
 */
public enum Visibility {
    VISIBLE,
    HIDDEN,
    GONE
}
