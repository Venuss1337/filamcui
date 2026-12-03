package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.MotionSpec;
import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.state.Observable;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.StyleSet;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.style.Tone;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.PaintContext;
import dev.wiktorfila.filamcui.ui.StylePart;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Progress along a thin track. Determinate bars show a fraction from 0 to 1 and glide to new values on the
 * settle spring. {@link #indeterminate()} bars show a segment sweeping across, for work of unknown length; under
 * reduced motion the segment pulses in place instead of moving.
 */
public final class ProgressBar extends Element<ProgressBar> {
    private final StylePart fill = new StylePart(Slots.PROGRESS_FILL);
    private final AnimatedFloat shown = new AnimatedFloat(0, MotionSpec.INSTANT);
    private float progress;
    private boolean indeterminate;
    private Tone tone = Tone.ACCENT;
    private float thickness = 3;
    private boolean started;
    private Theme tonedFor;

    public ProgressBar() {
        setWantsFrames(true);
    }

    @Override
    protected Slot defaultSlot() {
        return Slots.PROGRESS_TRACK;
    }

    /** Sets the fraction done, 0 to 1. */
    public ProgressBar progress(float fraction) {
        if (!Float.isFinite(fraction)) throw new IllegalArgumentException("Progress must be finite");
        progress = Math.clamp(fraction, 0, 1);
        indeterminate = false;
        if (root() != null && started) {
            shown.setSpec(effectiveTheme().motion().settle());
            shown.animateTo(progress, root());
        } else {
            shown.snapTo(progress);
        }
        return this;
    }

    /** Follows a getter once per frame. */
    public ProgressBar progress(Supplier<Float> fraction) {
        Objects.requireNonNull(fraction);
        return watch(fraction, value -> progress(value == null ? 0 : value));
    }

    public ProgressBar progress(Observable<? extends Number> fraction) {
        return watch(fraction, value -> progress(value == null ? 0 : value.floatValue()));
    }

    public ProgressBar indeterminate() {
        indeterminate = true;
        return this;
    }

    /** Colors the bar with a tone, for example warning as a limit nears. Accent by default. */
    public ProgressBar tone(Tone value) {
        tone = Objects.requireNonNull(value);
        tonedFor = null;
        return this;
    }

    public ProgressBar thickness(float units) {
        thickness = units;
        markLayoutDirty();
        return this;
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        started = true;
        Theme theme = effectiveTheme();
        if (theme != null && tonedFor != theme) {
            fill.setOverride(tone == Tone.ACCENT ? null : StyleSet.builder().background(theme.colors().tone(tone)).build());
            tonedFor = theme;
        }
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return constraints.clamp(80, thickness);
    }

    @Override
    protected String narrationRole() {
        return "progress";
    }

    @Override
    protected String narrationValue() {
        return indeterminate ? "busy" : Math.round(progress * 100) + " percent";
    }

    @Override
    protected void paint(PaintContext context) {
        super.paint(context);
        Theme theme = context.theme();
        fill.update(theme, context.states(), context);
        Rect bounds = context.bounds();
        if (indeterminate) {
            double time = context.now();
            if (context.reducedMotion()) {
                float pulse = (float) (0.45 + 0.35 * (0.5 + 0.5 * Math.cos(time * Math.PI)));
                try (var fade = context.fade(pulse)) {
                    fill.paintBox(context, bounds);
                }
                return;
            }
            // A segment a third of the track long sweeps across every 1.4 seconds, clipped to the track.
            float cycle = (float) ((time % 1.4) / 1.4);
            float segment = bounds.width() / 3;
            float x = bounds.x() - segment + cycle * (bounds.width() + segment);
            try (var clip = context.clip(bounds)) {
                fill.paintBox(context, new Rect(x, bounds.y(), segment, bounds.height()));
            }
            return;
        }
        float width = bounds.width() * Math.clamp(shown.value(context), 0, 1);
        if (width > 0.01f) fill.paintBox(context, new Rect(bounds.x(), bounds.y(), Math.max(width, bounds.height()), bounds.height()));
    }
}
