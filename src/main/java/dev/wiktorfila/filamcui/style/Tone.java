package dev.wiktorfila.filamcui.style;

/**
 * The meaning of a badge, callout, progress bar or toast. Each tone maps to a role in the {@link ColorScheme}.
 * Pair tones with text or an icon: color must never be the only signal.
 */
public enum Tone {
    NEUTRAL,
    ACCENT,
    SUCCESS,
    WARNING,
    DANGER
}
