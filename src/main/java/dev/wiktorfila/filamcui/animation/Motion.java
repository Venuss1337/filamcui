package dev.wiktorfila.filamcui.animation;

/**
 * FilaMCUI's motion vocabulary, inherited from FilaScope. Each preset has one job, which keeps an interface's
 * motion consistent:
 *
 * <ul>
 *   <li>{@link #QUICK}: direct feedback such as hover and press. Fast, no overshoot.</li>
 *   <li>{@link #GLIDE}: things that move to a new place, such as a selection lens, a toggle knob or a page.
 *   A touch of overshoot reads as momentum.</li>
 *   <li>{@link #SETTLE}: values that follow data, such as numbers and bars. Calm, no overshoot.</li>
 *   <li>{@link #FLOW}: slow, ambient changes such as a chart rescaling.</li>
 *   <li>{@link #FADE}: appearing and disappearing content, as a short tween.</li>
 *   <li>{@link #ENTER}: content arriving, such as a dialog or a page, as a decelerating tween.</li>
 * </ul>
 */
public final class Motion {
    private Motion() {}

    public static final MotionSpec QUICK = MotionSpec.spring(7, 1);
    public static final MotionSpec GLIDE = MotionSpec.spring(3.6, 0.84);
    public static final MotionSpec SETTLE = MotionSpec.spring(2.4, 1);
    public static final MotionSpec FLOW = MotionSpec.spring(1.6, 1);
    public static final MotionSpec FADE = MotionSpec.tween(0.16, Easing.STANDARD);
    public static final MotionSpec ENTER = MotionSpec.tween(0.32, Easing.EASE_OUT);
}
