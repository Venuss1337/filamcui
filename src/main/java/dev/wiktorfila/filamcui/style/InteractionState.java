package dev.wiktorfila.filamcui.style;

/**
 * The interaction states a style can react to. An element can be in several at once, for example hovered and
 * checked. Elements keep their states as a bit set; {@link #bit()} is this state's bit.
 *
 * <p>The declaration order is the style precedence: when several active states set the same property, the later
 * one in this list wins. So a selected tab keeps its selected color while hovered, and a disabled control looks
 * disabled whatever else is true.
 */
public enum InteractionState {
    /** The pointer is over the element. */
    HOVERED,
    /** The element has keyboard focus and the last input came from the keyboard. */
    FOCUSED,
    /** The primary button is held down on the element. */
    PRESSED,
    /** The element is the chosen item of a group: a tab, a list row, a segment. */
    SELECTED,
    /** A two-state control is on: a checkbox, a switch, a toggle button. */
    CHECKED,
    /** The element's value is invalid. */
    ERROR,
    /** The element does not respond to input. */
    DISABLED;

    public int bit() {
        return 1 << ordinal();
    }

    public boolean in(int states) {
        return (states & bit()) != 0;
    }
}
