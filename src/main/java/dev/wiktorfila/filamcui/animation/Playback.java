package dev.wiktorfila.filamcui.animation;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.DoubleConsumer;

/**
 * Plays an {@link Animation} on an interface clock and writes each frame's value to a property.
 *
 * <p>Inside an interface, start playbacks with {@code element.play(animation, property)}. The element's root
 * updates them once per frame, before layout, and stops them when the element leaves the interface, so a
 * playback never outlives its screen. Several playbacks started in the same frame stay in step because they
 * share the clock.
 *
 * <p>Control:
 * <ul>
 *   <li>{@link #reverse()} turns around from the current position, so interrupting never jumps.</li>
 *   <li>{@link #cancel()} stops where it is. The completion callback does not run.</li>
 *   <li>{@link #finish()} jumps to the end, applies the final value and runs the completion callback.</li>
 * </ul>
 *
 * <p>Under reduced motion a playback jumps to its end on its first update. An endless animation applies its
 * first value and finishes.
 */
public final class Playback {
    private final Animation animation;
    private final DoubleConsumer property;
    private final List<Runnable> completionCallbacks = new ArrayList<>(1);
    private double position;
    private double lastTime = Double.NaN;
    private int direction = 1;
    private boolean done;

    public Playback(Animation animation, DoubleConsumer property) {
        this.animation = Objects.requireNonNull(animation);
        this.property = Objects.requireNonNull(property);
    }

    /** Runs {@code callback} once when the playback reaches its end, or immediately if it already has. */
    public Playback onComplete(Runnable callback) {
        Objects.requireNonNull(callback);
        if (done && direction != 0) callback.run();
        else completionCallbacks.add(callback);
        return this;
    }

    /**
     * Advances to the context's time, applies the value and returns true while the playback is still running.
     * Called by the interface root; call it yourself only when you drive a playback outside an interface.
     */
    public boolean update(MotionContext context) {
        if (done) return false;
        double now = context.now();
        if (Double.isNaN(lastTime)) lastTime = now;
        double duration = animation.duration();
        if (context.reducedMotion()) {
            position = direction > 0 && Double.isFinite(duration) ? duration : 0;
            property.accept(animation.sample(position));
            complete();
            return false;
        }
        position += Math.max(0, now - lastTime) * direction;
        lastTime = now;
        boolean reachedEnd = direction > 0 && position >= duration || direction < 0 && position <= 0;
        position = Math.clamp(position, 0, duration);
        property.accept(animation.sample(position));
        if (reachedEnd) {
            complete();
            return false;
        }
        return true;
    }

    /** Plays back towards the start from the current position. Calling it again plays forwards again. */
    public void reverse() {
        if (!Double.isFinite(animation.duration())) {
            throw new IllegalStateException("An endless animation has no end to return from");
        }
        direction = direction >= 0 ? -1 : 1;
        if (done) {
            done = false;
        }
    }

    /** Stops at the current value. Completion callbacks do not run. */
    public void cancel() {
        done = true;
        direction = 0;
        completionCallbacks.clear();
    }

    /** Jumps to the end, applies the final value and completes. */
    public void finish() {
        if (done) return;
        double duration = animation.duration();
        position = direction >= 0 && Double.isFinite(duration) ? duration : 0;
        property.accept(animation.sample(position));
        complete();
    }

    public boolean isRunning() {
        return !done;
    }

    /** Seconds into the animation. */
    public double position() {
        return position;
    }

    private void complete() {
        done = true;
        List<Runnable> callbacks = List.copyOf(completionCallbacks);
        completionCallbacks.clear();
        for (Runnable callback : callbacks) callback.run();
    }

    /** Runs {@code callback} once after every one of the playbacks has completed. Cancelled ones never complete. */
    public static void afterAll(Runnable callback, Playback... playbacks) {
        Objects.requireNonNull(callback);
        int[] remaining = {playbacks.length};
        if (remaining[0] == 0) {
            callback.run();
            return;
        }
        for (Playback playback : playbacks) {
            playback.onComplete(() -> {
                if (--remaining[0] == 0) callback.run();
            });
        }
    }
}
