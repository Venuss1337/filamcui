package dev.wiktorfila.filamcui.style;

/**
 * The purpose of a piece of text. The theme's {@link Typography} turns a role into a font, so text follows theme
 * changes. Prefer roles over explicit fonts.
 */
public enum TextRole {
    /** Very large figures, such as a frame rate or a score. Light display face. */
    DISPLAY,
    /** Large figures and page headlines. */
    HEADLINE,
    /** Screen and window titles. */
    TITLE,
    /** Section and card headings. */
    HEADING,
    /** Ordinary interface text. */
    BODY,
    /** Emphasised body text, such as setting names and button labels. */
    BODY_STRONG,
    /** Numbers in tables and readouts. Digits are tabular, so columns of numbers line up. */
    VALUE,
    /** Descriptions, hints and secondary details. */
    CAPTION,
    /** Emphasised small text, such as chip and segment labels. */
    CAPTION_STRONG,
    /** Small spaced capitals that name a group, such as "PROFILING". Write the text in capitals. */
    LABEL
}
