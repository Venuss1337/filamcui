package dev.wiktorfila.filamcui.ui;

/**
 * The services an interface needs from its host. Inside Minecraft the screen and HUD hosts supply an
 * implementation backed by the game; tests use {@link #headless()}.
 *
 * <p>Keeping these behind an interface is what lets {@link UiRoot} and every element run in unit tests without a
 * game window.
 */
public interface UiPlatform {
    /** Device pixels per GUI unit, at least 1. Used for pixel snapping. */
    int guiScale();

    String clipboard();

    void setClipboard(String text);

    /**
     * Turns the platform's text input on for {@code owner} or off. Minecraft 26.3 delivers typed characters only
     * while text input is on, and on some platforms shows an input method window at the caret.
     */
    void textInput(Object owner, boolean active);

    /** Plays the interface click sound. Only called when the theme enables interaction sounds. */
    void playClickSound();

    /** A platform with no window: an internal clipboard and no sounds. */
    static UiPlatform headless() {
        return new UiPlatform() {
            private String clipboard = "";

            @Override public int guiScale() { return 1; }
            @Override public String clipboard() { return clipboard; }
            @Override public void setClipboard(String text) { clipboard = text; }
            @Override public void textInput(Object owner, boolean active) {}
            @Override public void playClickSound() {}
        };
    }
}
