package dev.wiktorfila.filamcui.animation;

/**
 * A color that blends smoothly to a new target, in premultiplied linear light like {@link Colors#interpolate}.
 *
 * <p>Internally it animates a progress value from 0 to 1 between the color shown when the target last changed
 * and the new target. Retargeting mid-blend starts from the color currently shown, so rapid changes never snap.
 * Colors are sRGB ARGB.
 */
public final class AnimatedColor {
    private final AnimatedFloat progress;
    private int from;
    private int to;
    private int lastShown;

    public AnimatedColor(int initial, MotionSpec spec) {
        progress = new AnimatedFloat(1, spec);
        from = initial;
        to = initial;
        lastShown = initial;
    }

    public void setSpec(MotionSpec spec) {
        progress.setSpec(spec);
    }

    public int target() {
        return to;
    }

    public void animateTo(int next, MotionContext context) {
        animateTo(next, context.now(), context.reducedMotion());
    }

    public void animateTo(int next, double now, boolean reducedMotion) {
        if (next == to) return;
        from = value(now, reducedMotion);
        to = next;
        if (reducedMotion) {
            snapTo(next);
            return;
        }
        progress.snapTo(0);
        progress.animateTo(1, now, false);
    }

    public void snapTo(int color) {
        from = color;
        to = color;
        lastShown = color;
        progress.snapTo(1);
    }

    public int value(MotionContext context) {
        return value(context.now(), context.reducedMotion());
    }

    public int value(double now, boolean reducedMotion) {
        if (from == to) return to;
        float t = progress.value(now, reducedMotion);
        if (!progress.isAnimating()) {
            from = to;
            lastShown = to;
            return to;
        }
        // Springs may overshoot past 1. Colors cannot, so the blend is clamped.
        lastShown = Colors.interpolate(from, to, Math.clamp(t, 0, 1));
        return lastShown;
    }

    public boolean isAnimating() {
        return from != to && progress.isAnimating();
    }
}
