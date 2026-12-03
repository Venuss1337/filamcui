package dev.wiktorfila.filamcui.ui;

/** The mouse cursor an element asks for while hovered. */
public enum CursorKind {
    DEFAULT,
    /** Something clickable: buttons, links, list rows. */
    POINTER,
    /** Editable text. */
    TEXT,
    /** Horizontal dragging, such as a slider or a column divider. */
    RESIZE_HORIZONTAL,
    /** Vertical dragging. */
    RESIZE_VERTICAL,
    /** A disabled control. */
    NOT_ALLOWED
}
