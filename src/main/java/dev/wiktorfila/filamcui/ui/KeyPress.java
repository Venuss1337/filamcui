package dev.wiktorfila.filamcui.ui;

/**
 * A key press delivered to the focused element. {@code key} is Minecraft's key code, which since Minecraft 26.3
 * is an SDL scancode: the physical key, independent of keyboard layout. Compare it with the constants in
 * {@code com.mojang.blaze3d.platform.InputConstants}, such as {@code InputConstants.KEY_RETURN}.
 *
 * <p>Editing shortcuts are resolved by the platform, which knows the host's conventions (Ctrl on Windows and
 * Linux, Cmd on macOS) and the keyboard layout, and are reported as a {@link Shortcut}.
 */
public record KeyPress(int key, int modifiers, Shortcut shortcut, boolean repeat) {
    // Minecraft's modifier bits. Each modifier has a left and a right bit; these masks accept either.
    public static final int MOD_SHIFT = 3;
    public static final int MOD_CONTROL = 192;
    public static final int MOD_ALT = 768;
    public static final int MOD_SUPER = 3072;

    // Scancodes the framework itself reacts to.
    public static final int KEY_RETURN = 40;
    public static final int KEY_ESCAPE = 41;
    public static final int KEY_BACKSPACE = 42;
    public static final int KEY_TAB = 43;
    public static final int KEY_SPACE = 44;
    public static final int KEY_HOME = 74;
    public static final int KEY_PAGE_UP = 75;
    public static final int KEY_DELETE = 76;
    public static final int KEY_END = 77;
    public static final int KEY_PAGE_DOWN = 78;
    public static final int KEY_RIGHT = 79;
    public static final int KEY_LEFT = 80;
    public static final int KEY_DOWN = 81;
    public static final int KEY_UP = 82;
    public static final int KEY_KEYPAD_ENTER = 88;

    /** Platform-resolved editing shortcuts. */
    public enum Shortcut { NONE, SELECT_ALL, COPY, CUT, PASTE, UNDO, REDO }

    public KeyPress {
        if (shortcut == null) shortcut = Shortcut.NONE;
    }

    /** A plain key press without modifiers, for tests and synthetic input. */
    public static KeyPress of(int key) {
        return new KeyPress(key, 0, Shortcut.NONE, false);
    }

    public boolean hasShift() { return (modifiers & MOD_SHIFT) != 0; }
    public boolean hasControl() { return (modifiers & MOD_CONTROL) != 0; }
    public boolean hasAlt() { return (modifiers & MOD_ALT) != 0; }
    public boolean hasSuper() { return (modifiers & MOD_SUPER) != 0; }

    /** Ctrl on Windows and Linux; Alt on macOS, where word movement uses Option. */
    public boolean hasWordModifier() { return hasControl() || hasAlt(); }

    public boolean isEscape() { return key == KEY_ESCAPE; }
    public boolean isTab() { return key == KEY_TAB; }
    public boolean isEnter() { return key == KEY_RETURN || key == KEY_KEYPAD_ENTER; }

    /** Enter or Space: the keys that activate buttons and toggles. */
    public boolean isActivation() { return isEnter() || key == KEY_SPACE; }
    public boolean isLeft() { return key == KEY_LEFT; }
    public boolean isRight() { return key == KEY_RIGHT; }
    public boolean isUp() { return key == KEY_UP; }
    public boolean isDown() { return key == KEY_DOWN; }
}
