package dev.wiktorfila.filamcui.style;

import dev.wiktorfila.filamcui.animation.Easing;
import dev.wiktorfila.filamcui.animation.Motion;
import dev.wiktorfila.filamcui.animation.MotionSpec;
import java.util.Objects;

/**
 * A theme's motion: the specs components use for each kind of change, how far content travels when it enters,
 * and how much a pressed control shrinks. See {@link Motion} for what each kind is for.
 *
 * <p>Reduced motion is not a theme setting. It is a preference of the person playing, set on the interface root
 * or globally, and it overrides every spec here.
 */
public record MotionTokens(MotionSpec quick, MotionSpec glide, MotionSpec settle, MotionSpec flow,
                           MotionSpec fade, MotionSpec enter, float travel, float pressScale) {
    public static final MotionTokens DEFAULT = new MotionTokens(Motion.QUICK, Motion.GLIDE, Motion.SETTLE, Motion.FLOW,
        Motion.FADE, Motion.ENTER, 6, 0.97f);

    /** Faster, with less travel and no overshoot, for tool-like themes. */
    public static final MotionTokens SNAPPY = new MotionTokens(MotionSpec.spring(10, 1), MotionSpec.spring(6, 1),
        MotionSpec.spring(4, 1), MotionSpec.spring(2.5, 1), MotionSpec.tween(0.1, Easing.STANDARD),
        MotionSpec.tween(0.18, Easing.EASE_OUT), 3, 0.98f);

    public MotionTokens {
        Objects.requireNonNull(quick);
        Objects.requireNonNull(glide);
        Objects.requireNonNull(settle);
        Objects.requireNonNull(flow);
        Objects.requireNonNull(fade);
        Objects.requireNonNull(enter);
        if (!(travel >= 0 && pressScale > 0 && pressScale <= 1)) throw new IllegalArgumentException("Invalid motion tokens");
    }
}
