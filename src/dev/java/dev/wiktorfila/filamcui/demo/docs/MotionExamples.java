package dev.wiktorfila.filamcui.demo.docs;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.Animation;
import dev.wiktorfila.filamcui.animation.Easing;
import dev.wiktorfila.filamcui.animation.Motion;
import dev.wiktorfila.filamcui.animation.MotionPreferences;
import dev.wiktorfila.filamcui.animation.Playback;
import dev.wiktorfila.filamcui.components.Button;
import dev.wiktorfila.filamcui.components.Flex;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.PaintContext;

/** docs/animation.md */
final class MotionExamples {
    private MotionExamples() {}

    // animation: a value that follows a target
    static final class LevelBar extends Element<LevelBar> {
        private final AnimatedFloat shown = new AnimatedFloat(0, Motion.SETTLE);
        private float level;

        LevelBar level(float value) {
            level = value;
            return this;
        }

        @Override
        protected Size measureContent(Constraints constraints) {
            return constraints.clamp(120, 4);
        }

        @Override
        protected void paint(PaintContext context) {
            shown.animateTo(level, context); // Retargets smoothly, keeping its velocity, when level changes.
            var colors = context.theme().colors();
            context.roundedRectangle(context.x(), context.y(), context.width(), context.height(), 2, colors.sunken());
            context.roundedRectangle(context.x(), context.y(), context.width() * shown.value(context), context.height(), 2, colors.accent());
        }
    }

    // animation: authored animation
    static final Animation SHAKE = Animation.keyframes(0)
        .to(0.05, -4, Easing.EASE_OUT)
        .to(0.15, 4, Easing.EASE_IN_OUT)
        .to(0.25, -2, Easing.EASE_IN_OUT)
        .to(0.32, 0, Easing.EASE_OUT)
        .build();

    static Button shakeOnError(Button button) {
        return button.onClick(() -> button.play(SHAKE, offset -> button.translateX((float) offset)));
    }

    // animation: sequences
    static Flex blinkingBadge() {
        Flex badge = row(badge("Recording")).gap(4);
        Animation blink = Animation.sequence(
            Animation.tween(1, 0.3, 0.6, Easing.EASE_IN_OUT),
            Animation.tween(0.3, 1, 0.6, Easing.EASE_IN_OUT)
        ).repeatForever();
        Playback playback = badge.play(blink, value -> badge.opacity((float) value));
        badge.onRightClick(event -> playback.cancel());
        return badge;
    }

    // animation: reduced motion
    static Element<?> reduceMotionSetting() {
        return toggle().bind(MotionPreferences::reducedMotion, MotionPreferences::setReducedMotion);
    }
}
