package dev.wiktorfila.filamcui.demo.showcase;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.Animation;
import dev.wiktorfila.filamcui.animation.Easing;
import dev.wiktorfila.filamcui.animation.Motion;
import dev.wiktorfila.filamcui.animation.MotionSpec;
import dev.wiktorfila.filamcui.animation.Playback;
import dev.wiktorfila.filamcui.components.ButtonVariant;
import dev.wiktorfila.filamcui.components.Flex;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icons;
import dev.wiktorfila.filamcui.ui.PaintContext;

/** The motion presets side by side, authored animations with playback control, and interruption. */
final class MotionSection {
    private MotionSection() {}

    static Element<?> build() {
        SpringTrack quick = new SpringTrack(Motion.QUICK);
        SpringTrack glide = new SpringTrack(Motion.GLIDE);
        SpringTrack settle = new SpringTrack(Motion.SETTLE);
        SpringTrack flow = new SpringTrack(Motion.FLOW);
        SpringTrack tween = new SpringTrack(Motion.ENTER);
        boolean[] right = {false};
        var presets = column(
            preset("Quick", "Hover and press feedback", quick),
            preset("Glide", "Selections and pages, a touch of overshoot", glide),
            preset("Settle", "Values that follow data", settle),
            preset("Flow", "Slow rescaling", flow),
            preset("Enter", "A decelerating tween for arrivals", tween),
            row(button("Move").variant(ButtonVariant.PRIMARY).onClick(() -> {
                right[0] = !right[0];
                for (SpringTrack track : new SpringTrack[]{quick, glide, settle, flow, tween}) track.moveTo(right[0] ? 1 : 0);
            }), caption("Click again mid-flight: springs keep their momentum and turn smoothly.")).gap(8)
        ).gap(7);

        // Authored animation: a card that pulses with keyframes, driven by a playback the buttons control.
        var card = column(icon(Icons.STAR).iconSize(12), text("Keyframes").role(TextRole.BODY_STRONG))
            .gap(4).align(Align.CENTER).styleSlot(Slots.CARD).padding(10).width(90);
        Animation pulse = Animation.keyframes(1)
            .to(0.12, 1.12, Easing.EASE_OUT)
            .to(0.32, 0.96, Easing.STANDARD)
            .to(0.5, 1, Easing.STANDARD)
            .build();
        Playback[] playback = new Playback[1];
        var authored = row(card,
            column(
                row(button("Pulse").onClick(() -> {
                        if (playback[0] != null) playback[0].cancel();
                        playback[0] = card.play(pulse, value -> card.scale((float) value));
                    }),
                    button("Pulse three times").onClick(() -> {
                        if (playback[0] != null) playback[0].cancel();
                        playback[0] = card.play(pulse.repeat(3), value -> card.scale((float) value));
                    }),
                    button("Fade out and in").onClick(() -> {
                        if (playback[0] != null) playback[0].cancel();
                        playback[0] = card.play(Animation.sequence(
                            Animation.tween(1, 0.15, 0.25, Easing.EASE_IN),
                            Animation.wait(0.2),
                            Animation.tween(0.15, 1, 0.35, Easing.EASE_OUT)), value -> card.opacity((float) value));
                    })).gap(5).wrap(true).lineGap(5),
                caption("Keyframes, repeats and sequences are immutable descriptions; a playback runs one on the "
                    + "interface clock and stops when its element leaves the screen.")
            ).gap(6).shrink(1)
        ).gap(14).align(Align.CENTER);

        return Blocks.page("Motion", "Springs for interaction, tweens and keyframes for authored transitions. Turn on reduce motion in the header to compare.",
            Blocks.group("Presets", "Each preset has one job, so motion stays consistent.", presets),
            Blocks.group("Authored animation", null, authored));
    }

    private static Flex preset(String name, String note, SpringTrack track) {
        return row(column(text(name).role(TextRole.BODY_STRONG), caption(note)).gap(1).width(150), track.grow(1)).gap(10);
    }

    /** A dot on a track, moved by one motion spec. A small custom element. */
    static final class SpringTrack extends Element<SpringTrack> {
        private final AnimatedFloat position;
        private float target;

        SpringTrack(MotionSpec spec) {
            position = new AnimatedFloat(0, spec);
        }

        void moveTo(float next) {
            target = next;
        }

        @Override
        protected Size measureContent(Constraints constraints) {
            return constraints.clamp(120, 10);
        }

        @Override
        protected void paint(PaintContext context) {
            position.animateTo(target, context);
            var colors = context.theme().colors();
            float y = context.centerY();
            context.roundedRectangle(context.x(), y - 1, context.width(), 2, 1, colors.border());
            float dot = 8;
            float x = context.x() + position.value(context) * (context.width() - dot);
            context.roundedRectangle(x, y - dot / 2, dot, dot, dot / 2, colors.accent());
        }
    }
}
