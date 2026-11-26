# FilaMCUI developer guide

This guide covers integrating FilaMCUI into a Fabric mod and using its public API. The code is taken from [`DocumentationExamples.java`](../src/dev/java/dev/wiktorfila/filamcui/demo/DocumentationExamples.java), which is compiled with the project.

FilaMCUI is a rendering and animation library, not a component framework. It draws and animates. Your mod owns screens, layout, input handling and state.

## 1. Add the dependency

FilaMCUI targets Minecraft 26.3, Fabric Loader 0.20.1+, Fabric API 0.167.0+26.3 and Java 25. Minecraft 26.3 is unobfuscated, so the library is a plain `implementation` dependency.

```groovy
repositories {
    ivy {
        url = uri('https://github.com/Venuss1337/filamcui/releases/download/')
        patternLayout { artifact 'v[revision]/[module]-[revision](-[classifier]).[ext]' }
        metadataSources { artifact() }
        content { includeModule('dev.wiktorfila', 'filamcui') }
    }
}

dependencies {
    implementation 'dev.wiktorfila:filamcui:1.0.0'
    include 'dev.wiktorfila:filamcui:1.0.0' // nests the JAR in yours
}
```

Add `"filamcui": ">=1.0.0"` to `depends` in your `fabric.mod.json`. With `include`, Fabric Loader loads the nested copy, or a newer standalone copy if the player has one. Without `include`, players must install the FilaMCUI JAR themselves.

FilaMCUI registers its shaders, mixin and reload listener from its own client entrypoint. You don't need to call anything at startup.

## 2. Draw in a frame

All drawing goes through a `Canvas`. Create one per frame from the `GuiGraphicsExtractor` that Minecraft passes to `Screen.extractRenderState` or to a Fabric `HudElement`. Don't keep a canvas between frames.

- Coordinates are logical GUI units, matching `Screen.width` and `height`.
- Colors are sRGB ARGB integers, for example `0xFFF3F6FA`.
- Draw order is submission order. Call `canvas.layer()` to start a new Minecraft GUI stratum, for example before a tooltip that must sit above other glass.

### Shapes

| Call | Draws |
|---|---|
| `surface(Rect, Corners, Material)` | A rounded rectangle with a material. Corners are clockwise from the top left and capped at half the shorter side. |
| `rectangle(Rect, int)` | An opaque or translucent square-cornered rectangle. |
| `rectangles(float[] xywh, int[] colors, int count)` | Many rectangles with their own colors in one element. Edges snap to device pixels, and each rectangle stays at least one pixel wide, so chart spikes never disappear. |
| `line(x0, y0, x1, y1, width, color)` | An antialiased segment with butt caps. |
| `polyline(float[] xy, width, color)` | A connected path with mitred joins. Points are interleaved XY and adjacent points must differ. |
| `area(float[] xy, baseline, color)` | The region between a plot with increasing X and a horizontal baseline. Draw a polyline above it for a crisp edge. |
| `image(Identifier, Rect, int tint)` | A texture managed by Minecraft's texture manager. |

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

Input arrays can be reused after each call. The canvas copies what it needs.

### Scopes

`transform(x, y, scaleX, scaleY, opacity)` and `clip(Rect)` return scopes. Use try-with-resources and close them in reverse order. Opacity multiplies through nested scopes. Clips are axis-aligned and align to GUI pixels.

```java
try (var fade = canvas.transform(0, rise, 1, 1, alpha);
     var clip = canvas.clip(content)) {
    // drawn translated, faded and clipped
}
```

## 3. Materials

A `Material` describes how a surface looks:

```java
new Material(fill, opacity, frost, grain, border, shadow, light)
```

| Parameter | Effect |
|---|---|
| `fill` | `Material.Gradient(start, end, degrees)`. 0° runs left to right, 90° top to bottom. `Gradient.solid(color)` for one color. |
| `opacity` | Multiplies the whole surface, shadow included. |
| `frost` | 0 is clear tinted glass and the cheapest path. Values above 0 mix in the blurred scene behind the interface. |
| `grain` | Film grain in device pixels, stable during animation. |
| `border` | `Material.Border(width, color)`, drawn inside the edge. |
| `shadow` | `Material.Shadow(softness, offsetX, offsetY, color)`. |
| `light` | 0–1. A key light from above: brighter upper rim, dimmer lower rim and a thin sheen. Computed in the shader at no extra cost. |

`Material.solid(color)` creates an opaque surface. `withOpacity` and `withFrost` derive variants.

Frosted surfaces sample the world or title-screen panorama as it was before GUI drawing. Overlapping glass doesn't refract other glass. The first frosted surface in a frame downsamples the scene and runs one blur pass. Every other frosted surface in that frame reuses the result. A frame without frost does neither, so keep HUDs and other always-visible overlays at `frost = 0`.

## 4. Text

Use a `Typeface` for interface typography. It points at a TrueType file in your mod's resources, for example `assets/yourmod/font/body.ttf`.

```java
static final Typeface BODY = new Typeface(Identifier.fromNamespaceAndPath("yourmod", "font/body.ttf"));
static final TextStyle LABEL = BODY.at(6.5f);

canvas.text(LABEL, "Frame time", x, baseline, 0xFFF3F6FA, Canvas.Align.LEFT);
```

- `y` is the **baseline**. Centre text optically with `y = top + (height + style.capHeight()) / 2`.
- Sizes and metrics are GUI units. `width`, `capHeight`, `ascent` and `descent` don't change with the GUI scale, so layout stays stable when the window or scale changes.
- `withSize` and `withTracking` (in ems) derive styles. Any `CharSequence` works, so a reused `StringBuilder` avoids allocating strings for changing numbers.
- Glyphs are rendered with light hinting at the actual GUI scale and placed on device pixels under an unscaled transform. Use a larger size, not a scaling transform, for large text.
- Positioning uses the font's advances and its legacy format 0 `kern` table. OpenType features are not shaped. Bake what you need, such as tabular figures, into the font when subsetting it.
- If a code point is missing, or the font cannot load, the line is drawn with Minecraft's font at the same cap height. `style.covers(text)` reports this.

Vanilla `Component` text, including resource-pack fonts, uses `canvas.text(font, component, x, y, color, align)` and `Canvas.textWidth(font, component)`.

## 5. Motion

Animation state belongs to the screen or HUD that shows it.

**Clock.** Create one `MotionClock` per interface and call `tick(System.nanoTime(), active)` once per frame. Use the returned time for every animation in that frame. Pass `active = false` while the window is unfocused or the interface is hidden. Gaps longer than 250 ms are skipped, so animations don't jump after a pause.

**Springs** suit values that follow changing data, hover feedback and positions. `Spring(initial, frequencyHz, dampingRatio, now)` uses an analytic solution, so the result doesn't depend on frame rate. `target(value, now, reduced)` keeps the current position and velocity, which makes every interruption smooth. Use one spring per scalar.

**Timelines** suit authored transitions. A `Timeline` is a list of keyframes, starting at zero with increasing times. `play(now, delay, reduced)` starts it. Use different delays to stagger tracks. `reverse(now, reduced)` turns it around from where it is, and `cancel(now)` holds it in place. `Easing` provides `LINEAR`, `SMOOTH`, `STANDARD`, `EASE_OUT` and `cubicBezier`.

**Colors.** Animate a 0–1 progress value and pass it to `Colors.interpolate(from, to, progress)`, which blends in premultiplied linear light.

**Reduced motion.** Every method takes a `reducedMotion` flag. When it is true, springs settle immediately and timelines jump to their end.

A screen that fades and rises in and responds to hover:

```java
private final MotionClock clock = new MotionClock();
private final Timeline open = new Timeline(List.of(
    new Timeline.Keyframe(0, 0, Easing.LINEAR),
    new Timeline.Keyframe(0.3, 1, Easing.EASE_OUT)));
private final Spring hover = new Spring(0, 6, 1, 0);
private boolean started;
private boolean pointerInside;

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
```

When animating measured data, keep the measured value separate from the displayed one. Retarget the spring only when a new measurement arrives, and draw raw values wherever exactness matters.

## 6. Resources and lifecycle

You don't create, resize or free GPU objects yourself.

- **Backdrop.** The shared half-resolution scene and blur textures are created by the first frosted surface. They are recreated after a window resize and released one frame after no frosted surface is drawn, on resource reload and at shutdown.
- **Fonts.** A face loads on first use. Faces and glyphs are released on resource reload, so a resource pack can replace your font, and they reload on next use.
- **Glyph atlas.** Up to four 1024 × 1024 single-channel pages. Pages persist across screens. They are released after 600 GUI frames without text, after a reload, or at the next frame if they overflow.
- **Your objects.** Canvases, materials, rectangles and text styles are plain values. Keep animation objects in the screen or HUD that owns them, and drop the screen when it closes.

Draw on the render thread inside GUI extraction only. Don't call `Canvas` methods from other threads or outside a frame.

## 7. Package overview

| Package | Use |
|---|---|
| `dev.wiktorfila.filamcui.render` | `Canvas` and `Material`. |
| `dev.wiktorfila.filamcui.text` | `Typeface` and `TextStyle`. |
| `dev.wiktorfila.filamcui.geometry` | `Rect`, `Corners` and `GraphGeometry`. |
| `dev.wiktorfila.filamcui.animation` | `MotionClock`, `Spring`, `Timeline`, `Easing` and `Colors`. |
| `dev.wiktorfila.filamcui.internal`, `mixin`, `client` | Implementation. Not a supported API. |

See [ARCHITECTURE.md](ARCHITECTURE.md) for how drawing reaches the GPU.
