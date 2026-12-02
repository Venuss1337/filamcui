package dev.wiktorfila.filamcui.animation;

/**
 * The framework-wide reduced-motion preference.
 *
 * <p>When reduced motion is on, every FilaMCUI interface replaces movement with immediate changes: hover and
 * selection still change color, pages and dialogs appear without sliding, and springs jump to their targets.
 * Functionality never depends on motion.
 *
 * <p>Applications usually connect this to their own accessibility setting. An individual interface can override it
 * with {@code UiRoot.setReducedMotion}. This is deliberately the only global switch in FilaMCUI: it is a preference
 * of the person playing, which should apply to every mod's interface alike.
 */
public final class MotionPreferences {
    private static volatile boolean reducedMotion;

    private MotionPreferences() {}

    public static boolean reducedMotion() {
        return reducedMotion;
    }

    public static void setReducedMotion(boolean value) {
        reducedMotion = value;
    }
}
