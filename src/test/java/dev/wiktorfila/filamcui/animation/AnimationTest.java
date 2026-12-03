package dev.wiktorfila.filamcui.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class AnimationTest {
    private static final double EPSILON = 1e-9;

    @Test
    void animatedFloatRetargetsSpringsWithoutJumping() {
        AnimatedFloat value = new AnimatedFloat(0, Motion.QUICK);
        value.animateTo(1, 0, false);
        float midway = value.value(0.05, false);
        assertTrue(midway > 0 && midway < 1);
        value.animateTo(-1, 0.05, false);
        // Retargeting keeps the position: sampling at the same time returns the same value.
        assertEquals(midway, value.value(0.05, false), 1e-6);
        // It keeps the velocity too, so it continues upwards for a moment before turning.
        assertTrue(value.value(0.0505, false) > midway);
        assertEquals(-1, value.value(10, false), 1e-6);
        assertFalse(value.isAnimating());
    }

    @Test
    void animatedFloatTweensAndSnapsUnderReducedMotion() {
        AnimatedFloat value = new AnimatedFloat(0, MotionSpec.tween(1, Easing.LINEAR));
        value.animateTo(10, 0, false);
        assertEquals(5, value.value(0.5, false), 1e-5);
        value.animateTo(0, 0.5, false);
        assertEquals(2.5, value.value(1.0, false), 1e-5);
        value.animateTo(8, 1.0, true);
        assertEquals(8, value.value(1.0, false), 1e-6);
        assertFalse(value.isAnimating());
    }

    @Test
    void animatedColorRetargetsFromTheColorShown() {
        AnimatedColor color = new AnimatedColor(0xFF000000, MotionSpec.tween(1, Easing.LINEAR));
        color.animateTo(0xFFFFFFFF, 0, false);
        int halfway = color.value(0.5, false);
        assertEquals(Colors.interpolate(0xFF000000, 0xFFFFFFFF, 0.5), halfway);
        color.animateTo(0xFF000000, 0.5, false);
        assertEquals(halfway, color.value(0.5, false));
        assertEquals(0xFF000000, color.value(1.5, false));
    }

    @Test
    void sequencesHoldValuesThroughWaitsAndRepeatsAlternate() {
        Animation rise = Animation.tween(0, 1, 1, Easing.LINEAR);
        Animation sequence = Animation.sequence(rise, Animation.wait(1), Animation.tween(1, 3, 1, Easing.LINEAR));
        assertEquals(3, sequence.duration(), EPSILON);
        assertEquals(0.5, sequence.sample(0.5), EPSILON);
        assertEquals(1, sequence.sample(1.5), EPSILON);
        assertEquals(2, sequence.sample(2.5), EPSILON);

        Animation pingPong = rise.alternating(2);
        assertEquals(0.25, pingPong.sample(0.25), EPSILON);
        assertEquals(0.75, pingPong.sample(1.25), EPSILON);
        assertEquals(0, pingPong.sample(5), EPSILON);
        assertEquals(0.5, rise.repeatForever().sample(7.5), EPSILON);
        assertEquals(0, rise.delayed(2).sample(1), EPSILON);
        assertEquals(0.5, rise.delayed(2).sample(2.5), EPSILON);
        assertEquals(0.75, rise.reversed().sample(0.25), EPSILON);
    }

    @Test
    void keyframesInterpolateWithPerSegmentEasing() {
        Keyframes pulse = Animation.keyframes(1).to(0.5, 2, Easing.LINEAR).to(1, 1, Easing.LINEAR).build();
        assertEquals(1.5, pulse.sample(0.25), EPSILON);
        assertEquals(2, pulse.sample(0.5), EPSILON);
        assertEquals(1, pulse.sample(3), EPSILON);
    }

    @Test
    void playbackReversesFromWhereItIsAndCompletesOnce() {
        List<Double> values = new ArrayList<>();
        int[] completions = {0};
        Playback playback = new Playback(Animation.tween(0, 10, 1, Easing.LINEAR), values::add)
            .onComplete(() -> completions[0]++);
        assertTrue(playback.update(MotionContext.fixed(5, false)));
        assertTrue(playback.update(MotionContext.fixed(5.6, false)));
        assertEquals(6, values.getLast(), 1e-9);
        playback.reverse();
        assertTrue(playback.update(MotionContext.fixed(5.8, false)));
        assertEquals(4, values.getLast(), 1e-9);
        assertFalse(playback.update(MotionContext.fixed(7, false)));
        assertEquals(0, values.getLast(), 1e-9);
        assertEquals(1, completions[0]);
        assertFalse(playback.update(MotionContext.fixed(8, false)));
        assertEquals(1, completions[0]);
    }

    @Test
    void playbackJumpsToTheEndUnderReducedMotionAndCancelSkipsCallbacks() {
        double[] last = {Double.NaN};
        boolean[] completed = {false};
        Playback reduced = new Playback(Animation.tween(0, 1, 5, Easing.LINEAR), value -> last[0] = value)
            .onComplete(() -> completed[0] = true);
        assertFalse(reduced.update(MotionContext.fixed(0, true)));
        assertEquals(1, last[0], EPSILON);
        assertTrue(completed[0]);

        boolean[] cancelledCompleted = {false};
        Playback cancelled = new Playback(Animation.tween(0, 1, 5, Easing.LINEAR), value -> {})
            .onComplete(() -> cancelledCompleted[0] = true);
        cancelled.update(MotionContext.fixed(0, false));
        cancelled.cancel();
        assertFalse(cancelled.update(MotionContext.fixed(10, false)));
        assertFalse(cancelledCompleted[0]);
    }
}
