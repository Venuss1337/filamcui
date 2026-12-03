# Animation

Motion in FilaMCUI is based on elapsed time, never on frame count, and every animation can be interrupted. There are two kinds:

- **Values that follow a target**: hover feedback, a selection indicator, a reading that changes. They use springs or tweens and retarget smoothly whenever the target changes.
- **Authored animations**: a shake, a pulse, an entrance. They have a known length and are described up front, then played.

Components already animate their own state changes, page switches and overlays. This page is for animating your own properties and components.

## Motion specs

A `MotionSpec` describes how a value moves:

| Spec | Behaviour |
|---|---|
| `MotionSpec.spring(frequency, damping)` | A critically damped or bouncy spring. Interrupting keeps position and velocity, so motion never jerks. |
| `MotionSpec.tween(seconds, easing)` | A fixed-length curve. Interrupting starts a new tween from the current value. |
| `MotionSpec.INSTANT` | No animation. |

`Motion` has presets with one job each, the same values FilaScope uses:

| Preset | Spec | Use |
|---|---|---|
| `QUICK` | spring 7 Hz, damping 1 | Hover and press feedback. |
| `GLIDE` | spring 3.6 Hz, damping 0.84 | Selections and indicators, with a touch of overshoot. |
| `SETTLE` | spring 2.4 Hz, damping 1 | Values that follow data. |
| `FLOW` | spring 1.6 Hz, damping 1 | Slow rescaling, such as chart axes. |
| `FADE` | tween 0.16 s, standard easing | Opacity changes. |
| `ENTER` | tween 0.32 s, ease out | Arrivals. |

A theme's `motion()` tokens hold the specs its components use, so a theme can be snappier or calmer.

## Values that follow a target

`AnimatedFloat` and `AnimatedColor` hold a value moving towards a target. Calling `animateTo` every frame is cheap: it only retargets when the target changes. Colours interpolate in linear light, so midpoints don't go muddy.

```java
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
```

The `context` argument is a `MotionContext`: it supplies the interface clock and the reduced-motion setting. Paint contexts and roots are motion contexts. `snapTo(value)` jumps without animating.

## Authored animations

An `Animation` is an immutable description of a number over time. Build one from parts:

| Factory | Produces |
|---|---|
| `Animation.tween(from, to, seconds, easing)` | One curve. |
| `Animation.keyframes(initial).to(time, value, easing)...build()` | A curve through keyframes; each segment has its own easing. |
| `Animation.wait(seconds)` | A pause. |
| `Animation.sequence(a, b, ...)` | One after another. |

and combine them: `delayed(seconds)`, `reversed()`, `repeat(count)`, `repeatForever()`, `alternating(count)` (back and forth), `alternatingForever()`.

```java
static final Animation SHAKE = Animation.keyframes(0)
    .to(0.05, -4, Easing.EASE_OUT)
    .to(0.15, 4, Easing.EASE_IN_OUT)
    .to(0.25, -2, Easing.EASE_IN_OUT)
    .to(0.32, 0, Easing.EASE_OUT)
    .build();

static Button shakeOnError(Button button) {
    return button.onClick(() -> button.play(SHAKE, offset -> button.translateX((float) offset)));
}
```

`Easing` has `LINEAR`, `SMOOTH`, `STANDARD`, `EASE_IN`, `EASE_OUT`, `EASE_IN_OUT` and `cubicBezier(x1, y1, x2, y2)`.

## Playing

`element.play(animation, property)` runs an animation on the element's interface clock and passes each frame's value to `property`. Animate visual properties (`opacity`, `scale`, `translateX`, `translateY`) so the animation never triggers layout.

The returned `Playback` controls it:

| Method | Effect |
|---|---|
| `reverse()` | Turns around from the current position, without a jump. |
| `cancel()` | Stops where it is. Completion callbacks don't run. |
| `finish()` | Jumps to the end, applies the final value and runs completion callbacks. |
| `onComplete(Runnable)` | Runs when the animation reaches its end. |
| `Playback.afterAll(callback, playbacks...)` | Runs once every one of several playbacks has completed. |

```java
Animation blink = Animation.sequence(
    Animation.tween(1, 0.3, 0.6, Easing.EASE_IN_OUT),
    Animation.tween(0.3, 1, 0.6, Easing.EASE_IN_OUT)
).repeatForever();
Playback playback = badge.play(blink, value -> badge.opacity((float) value));
```

**Parallel** animations are separate playbacks: started in the same frame, they share the clock and stay in step. **Staggering** uses `delayed`.

Playbacks stop when their element leaves the interface, so they never outlive a screen.

## Reduced motion

`MotionPreferences.setReducedMotion(true)` applies to every interface: springs and tweens jump to their targets, playbacks jump to their end on their first update (an endless animation applies its first value and stops), and moving indicators such as spinners and skeleton shimmer switch to still or gently pulsing forms. Offer it in your settings:

```java
toggle().bind(MotionPreferences::reducedMotion, MotionPreferences::setReducedMotion);
```

`UiRoot.setReducedMotion(Boolean)` overrides the global value for one interface; `null` follows it again.

## Low-level motion

`MotionClock`, `Spring` and `Timeline` from FilaMCUI 1.0 remain for code that draws with `Canvas` directly. See [Custom rendering](custom-rendering.md#motion).
