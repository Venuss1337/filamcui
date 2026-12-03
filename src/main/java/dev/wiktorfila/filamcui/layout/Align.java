package dev.wiktorfila.filamcui.layout;

/**
 * How an element sits across the flow of its container, or inside a grid cell or stack.
 *
 * <ul>
 *   <li>{@link #START}: top of a row, left of a column.</li>
 *   <li>{@link #CENTER}: centred in the available space.</li>
 *   <li>{@link #END}: bottom of a row, right of a column.</li>
 *   <li>{@link #STRETCH}: fills the available space, unless the element has an explicit size on that axis.</li>
 *   <li>{@link #BASELINE}: in a row, lines up the first text baselines of its items. Elsewhere it behaves like START.</li>
 * </ul>
 */
public enum Align {
    START,
    CENTER,
    END,
    STRETCH,
    BASELINE;

    /** Offset of an item of {@code size} inside {@code space}. STRETCH and BASELINE resolve to the start here. */
    public float offset(float space, float size) {
        return switch (this) {
            case CENTER -> (space - size) * 0.5f;
            case END -> space - size;
            default -> 0;
        };
    }
}
