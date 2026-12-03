# Custom rendering

Below the element tree is the drawing layer FilaMCUI 1.0 consisted of: `Canvas`, `Material`, `Typeface`, and the motion primitives `MotionClock`, `Spring` and `Timeline`. Elements use it to paint. Use it directly when:

- you paint inside a custom element and need something `PaintContext` doesn't offer (`context.canvas()` gives the canvas), or
- you draw in a screen or HUD that doesn't use elements at all.

Everything is drawn through Minecraft's own GUI extraction pipeline: Minecraft compiles the shaders, batches the vertices and submits the draws, on OpenGL and Vulkan alike.

## A canvas per frame

Create a `Canvas` from the `GuiGraphicsExtractor` Minecraft passes to `Screen.extractRenderState` or a Fabric `HudElement`. Don't keep it between frames.

- Coordinates are GUI units, matching `Screen.width` and `height`. Colours are sRGB ARGB.
- Draw order is submission order. `canvas.layer()` starts a new Minecraft GUI stratum, for example before something that must sit above other glass.

```java
static final Typeface BODY = new Typeface(Identifier.fromNamespaceAndPath("yourmod", "font/body.ttf"));
static final TextStyle LABEL = BODY.at(6.5f);
static final Material GLASS = new Material(
    new Material.Gradient(0xA8262E3D, 0xC70F131B, 112), // top-left to bottom-right tint
    1f,     // opacity
    0.9f,   // frost: how much blurred scene shows through
    0.2f,   // grain
    new Material.Border(0.55f, 0x52FFFFFF),
    new Material.Shadow(20, 0, 8, 0x8C02040A),
    0.85f   // key light on the upper edge
);

static void panel(GuiGraphicsExtractor graphics, float[] frameTimes) {
    var canvas = new Canvas(graphics);
    var panel = new Rect(12, 12, 180, 80);
    canvas.surface(panel, Corners.uniform(12), GLASS);
    canvas.text(LABEL, "Frame time", 22, 22 + LABEL.capHeight(), 0xFFF3F6FA, Canvas.Align.LEFT);
    try (var clip = canvas.clip(new Rect(20, 30, 164, 54))) {
        canvas.area(frameTimes, 84, 0x336DA7EC);
        canvas.polyline(frameTimes, 1.2f, 0xFF6DA7EC);
    }
}
```

## Shapes

| Call | Draws |
|---|---|
| `surface(Rect, Corners, Material)` | A rounded rectangle with a material. Corners run clockwise from the top left and are capped at half the shorter side. |
| `rectangle(Rect, int)` | A square-cornered rectangle. |
| `rectangles(float[] xywh, int[] colors, int count)` | Many rectangles in one element. Edges snap to device pixels and each stays at least one pixel wide, so chart spikes never disappear. |
| `line(x0, y0, x1, y1, width, color)` | An antialiased segment with butt caps. |
| `polyline(float[] xy, width, color)` | A connected path with mitred joins. Points are interleaved X and Y; neighbours must differ. |
| `area(float[] xy, baseline, color)` | The region between a plot with increasing X and a horizontal baseline. |
| `image(Identifier, Rect, int tint)` | A texture from Minecraft's texture manager. |
| `item(ItemStack, x, y, size, decorations)` | An item stack through Minecraft's item renderer. |
| `text(TextStyle, CharSequence, x, baseline, color, align)` | TrueType text. A `Component` overload draws Minecraft text. |

```java
static void columns(Canvas canvas, Rect plot, float[] milliseconds, float scale) {
    float[] xywh = new float[milliseconds.length * 4];
    int[] colors = new int[milliseconds.length];
    float width = plot.width() / milliseconds.length;
    for (int i = 0; i < milliseconds.length; i++) {
        float height = Math.min(1, milliseconds[i] / scale) * plot.height();
        xywh[i * 4] = plot.x() + i * width;
        xywh[i * 4 + 1] = plot.bottom() - height;
        xywh[i * 4 + 2] = width;
        xywh[i * 4 + 3] = height;
        colors[i] = milliseconds[i] >= 33.3f ? 0xFFF5B23D : 0xCC6DA7EC;
    }
    canvas.rectangles(xywh, colors, milliseconds.length);
}
```

Input arrays can be reused after each call; the canvas copies what it needs.

## Scopes

`transform(x, y, scaleX, scaleY, opacity)` and `clip(Rect)` return scopes. Use try-with-resources and close them in reverse order. Opacity multiplies through nested scopes. Clips are axis-aligned and align to GUI pixels.

```java
try (var fade = canvas.transform(0, rise, 1, 1, alpha);
     var clip = canvas.clip(content)) {
    // drawn translated, faded and clipped
}
```

## Text

- `y` is the **baseline**. Centre text optically with `y = top + (height + style.capHeight()) / 2`.
- Metrics (`width`, `capHeight`, `ascent`, `descent`) are GUI units and don't change with the GUI scale.
- `withSize` and `withTracking` (in ems) derive styles. Any `CharSequence` works, so a reused `StringBuilder` avoids allocating strings for changing numbers.
- Glyphs are rasterised at the actual pixel size and placed on device pixels under an unscaled transform. Use a larger size, not a scaling transform, for large text.
- Missing characters fall back to Minecraft's font at the same cap height; `style.covers(text)` reports it.

See [Typography](typography.md) and [Materials](materials.md).

## Motion

Elements get their clock from their root. Outside the element tree, keep one `MotionClock` per interface and advance it once per frame:

```java
private final MotionClock clock = new MotionClock();
private final Spring shown = new Spring(0, 2.4, 1, 0);

void frame(Canvas canvas, double measured, boolean changed, boolean reducedMotion) {
    double now = clock.tick(System.nanoTime(), Minecraft.getInstance().isWindowActive());
    if (changed) shown.target(measured, now, reducedMotion);
    double value = shown.advance(now, reducedMotion);
    canvas.text(LABEL, String.format("%.0f FPS", value), 20, 40, 0xFFFFFFFF, Canvas.Align.LEFT);
}
```

- **Clock.** `tick(nanoTime, active)` returns seconds. Pass `active = false` while the window is unfocused or the interface hidden; gaps over 250 ms are skipped.
- **Springs** use an analytic solution, so results don't depend on frame rate. `target(value, now, reduced)` keeps the current position and velocity.
- **Timelines** are keyframes with `play(now, delay, reduced)`, `reverse(now, reduced)` and `cancel(now)`.
- **Colours** blend in premultiplied linear light with `Colors.interpolate(from, to, progress)`.
- Every method takes a reduced-motion flag; pass `MotionPreferences.reducedMotion()`.

A screen with an opening transition and hover feedback, entirely without elements:

```java
static final class ExampleScreen extends Screen {
    private final MotionClock clock = new MotionClock();
    private final Timeline open = new Timeline(List.of(
        new Timeline.Keyframe(0, 0, Easing.LINEAR),
        new Timeline.Keyframe(0.3, 1, Easing.EASE_OUT)));
    private final Spring hover = new Spring(0, 6, 1, 0);
    private boolean started;
    private boolean pointerInside;

    ExampleScreen() {
        super(Component.literal("Example"));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        double now = clock.tick(System.nanoTime(), minecraft.isWindowActive());
        if (!started) {
            started = true;
            open.play(now, 0, false);
        }
        float shown = (float) open.sample(now, false);
        Rect card = new Rect(width / 2f - 90, height / 2f - 40, 180, 80);
        boolean inside = mouseX >= card.x() && mouseX < card.right() && mouseY >= card.y() && mouseY < card.bottom();
        if (inside != pointerInside) {
            pointerInside = inside;
            hover.target(inside ? 1 : 0, now, false);
        }
        float lift = (float) hover.advance(now, false);

        var canvas = new Canvas(graphics);
        try (var fade = canvas.transform(0, (1 - shown) * 6 - lift * 2, 1, 1, shown)) {
            canvas.surface(card, Corners.uniform(14), GLASS);
            int ink = Colors.interpolate(0xFFB9C3CF, 0xFFFFFFFF, lift);
            canvas.text(LABEL, "Hover me", card.x() + card.width() / 2, card.y() + 44, ink, Canvas.Align.CENTER);
        }
    }
}
```

## Threading

Draw on the render thread during GUI extraction only. Don't call `Canvas` methods from other threads or outside a frame.
