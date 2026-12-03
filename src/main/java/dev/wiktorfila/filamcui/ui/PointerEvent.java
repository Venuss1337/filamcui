package dev.wiktorfila.filamcui.ui;

/**
 * A mouse button press, release, drag or move, delivered to an element.
 *
 * <p>{@code x} and {@code y} are in the receiving element's own coordinates: (0, 0) is its top left and
 * (width, height) its bottom right, whatever its position, scroll offset or visual scale. {@code screenX} and
 * {@code screenY} are GUI coordinates of the whole screen.
 *
 * <p>Buttons use Minecraft's numbering: {@link #PRIMARY} (left), {@link #MIDDLE}, {@link #SECONDARY} (right),
 * {@link #BACK} and {@link #FORWARD}.
 */
public record PointerEvent(float x, float y, float screenX, float screenY, int button, int modifiers, int clickCount) {
    public static final int PRIMARY = 1;
    public static final int MIDDLE = 2;
    public static final int SECONDARY = 3;
    public static final int BACK = 4;
    public static final int FORWARD = 5;

    public boolean isPrimary() { return button == PRIMARY; }
    public boolean isSecondary() { return button == SECONDARY; }
    public boolean hasShift() { return (modifiers & KeyPress.MOD_SHIFT) != 0; }
    public boolean hasControl() { return (modifiers & KeyPress.MOD_CONTROL) != 0; }
    public boolean hasAlt() { return (modifiers & KeyPress.MOD_ALT) != 0; }

    /** True for the second press of a double click. */
    public boolean isDoubleClick() { return clickCount == 2; }

    /** The same event in another element's coordinates. */
    PointerEvent relativeTo(float localX, float localY) {
        return new PointerEvent(localX, localY, screenX, screenY, button, modifiers, clickCount);
    }
}
