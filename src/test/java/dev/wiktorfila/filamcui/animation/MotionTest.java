package dev.wiktorfila.filamcui.animation;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class MotionTest {
    @Test
    void bezierSolvesForTimeRatherThanParameter() {
        var easing = Easing.cubicBezier(0.42, 0, 0.58, 1);
        assertEquals(0, easing.apply(0));
        assertEquals(1, easing.apply(1));
        assertEquals(0.12916, easing.apply(0.25), 0.00002);
        assertEquals(0.5, easing.apply(0.5), 1e-6);
        assertEquals(0.5, Easing.cubicBezier(0, 0, 0, 1).apply(0.125), 1e-6);
        assertThrows(IllegalArgumentException.class, () -> Easing.cubicBezier(-0.1, 0, 1, 1));
    }

    @Test
    void samplingDoesNotChangeSpringAtAnyDampingRegime() {
        for (double damping : new double[]{0.45, 0.999999, 1, 1.000001, 1.7}) {
            var direct = new Spring(5, 2, damping, 0);
            var frequent = new Spring(5, 2, damping, 0);
            direct.target(20, 0, false);
            frequent.target(20, 0, false);
            for (int i = 1; i <= 144; i++) frequent.advance(i / 480.0, false);
            assertEquals(direct.advance(0.3, false), frequent.advance(0.3, false), 1e-10);
            assertEquals(direct.velocity(), frequent.velocity(), 1e-9);
        }
    }

    @Test
    void springRetargetsWithoutJumpAndCanCancelOrSnap() {
        var spring = new Spring(0, 2, 0.75, 0);
        spring.target(10, 0, false);
        double before = spring.advance(0.1, false);
        double velocity = spring.velocity();
        spring.target(-15, 0.1, false);
        assertEquals(before, spring.advance(0.1, false));
        assertEquals(velocity, spring.velocity());
        assertEquals(before, spring.advance(0.05, false));
        assertTrue(spring.advance(0.100001, false) > before);
        spring.cancel(0.2);
        double held = spring.advance(2, false);
        assertFalse(spring.active());
        assertEquals(held, spring.advance(3, false));
        spring.target(4, 3, true);
        assertEquals(4, spring.advance(3, true));
        spring.target(18, 3, false);
        assertEquals(18, spring.advance(100_000, false));
    }

    @Test
    void clockIgnoresBackwardsSamplesLongGapsAndFocusChanges() {
        var clock = new MotionClock();
        assertEquals(0, clock.tick(1_000_000_000L, true));
        assertEquals(0.016, clock.tick(1_016_000_000L, true), 1e-12);
        assertEquals(0.016, clock.tick(1_010_000_000L, true), 1e-12);
        assertEquals(0.016, clock.tick(8_000_000_000L, true), 1e-12);
        assertEquals(0.016, clock.tick(8_016_000_000L, false), 1e-12);
        assertEquals(0.016, clock.tick(8_033_000_000L, true), 1e-12);
        assertEquals(0.032, clock.tick(8_049_000_000L, true), 1e-12);
    }

    @Test
    void timelineSupportsDelayReverseAndCancelWithoutValueJump() {
        var track = new Timeline(List.of(new Timeline.Keyframe(0, 0, Easing.LINEAR),
            new Timeline.Keyframe(1, 10, Easing.LINEAR), new Timeline.Keyframe(2, 20, Easing.LINEAR)));
        track.play(2, 0.5, false);
        assertEquals(0, track.sample(2.4, false));
        assertEquals(15, track.sample(4, false), 1e-12);
        track.reverse(4, false);
        assertEquals(15, track.sample(4, false), 1e-12);
        assertEquals(10, track.sample(4.5, false), 1e-12);
        track.cancel(5);
        assertEquals(5, track.sample(8, false), 1e-12);
        assertFalse(track.active());
        track.play(8, 5, true);
        assertEquals(20, track.sample(8, true));
    }

    @Test
    void colorInterpolationTracksAlphaAndAvoidsColorFringes() {
        assertEquals(0x80FF0000, Colors.interpolate(0xFFFF0000, 0x000000FF, 0.5));
        assertEquals(0xFFBCBCBC, Colors.interpolate(0xFF000000, 0xFFFFFFFF, 0.5));
    }
}
