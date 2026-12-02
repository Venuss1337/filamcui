package dev.wiktorfila.filamcui.ui;

/**
 * A mouse wheel or trackpad scroll over an element. Deltas are in wheel notches: positive {@code deltaY} scrolls
 * content up (the wheel turned away from the player), positive {@code deltaX} scrolls content left. Coordinates
 * are like {@link PointerEvent}'s.
 */
public record ScrollEvent(float x, float y, float screenX, float screenY, double deltaX, double deltaY, int modifiers) {
    public boolean hasShift() {
        return (modifiers & KeyPress.MOD_SHIFT) != 0;
    }

    ScrollEvent relativeTo(float localX, float localY) {
        return new ScrollEvent(localX, localY, screenX, screenY, deltaX, deltaY, modifiers);
    }
}
