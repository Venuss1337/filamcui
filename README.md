# FilaMCUI

[![Release](https://img.shields.io/github/v/release/Venuss1337/filamcui)](https://github.com/Venuss1337/filamcui/releases/latest)
[![Build](https://github.com/Venuss1337/filamcui/actions/workflows/build.yml/badge.svg)](https://github.com/Venuss1337/filamcui/actions/workflows/build.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue)](LICENSE)
[![Minecraft 26.3](https://img.shields.io/badge/Minecraft-26.3-62B47A)](https://www.minecraft.net/)
[![Fabric](https://img.shields.io/badge/loader-Fabric-DBD0B4)](https://fabricmc.net/)

FilaMCUI is a lightweight rendering and animation library for Minecraft client interfaces. It draws with Minecraft's own GUI pipeline and a small set of shaders. There is no browser runtime, web view or retained component tree. It provides the drawing and motion layer, and your mod keeps control of its screens, layout and interaction.

![FilaScope's frosted glass interface over the title screen panorama](docs/images/filascope-glass.jpg)

<sub>[FilaScope](https://github.com/Venuss1337/filascope), a performance profiler built with FilaMCUI.</sub>

## What it provides

- **Shapes.** Rounded rectangles with independent corners, antialiased in the fragment shader. Polylines with mitred joins, filled plot areas and batched axis-aligned rectangles for dense charts. Rectangular clipping and scoped translation, scale and opacity.
- **Materials.** Linear gradients, borders, soft shadows, film grain and an optional key light that brightens the upper rim. **Frosted glass** samples one shared, blurred copy of the world or panorama behind the interface.
- **Typography.** TrueType fonts rasterized by FreeType at the current GUI scale, pixel-snapped, kerned and cached in a shared atlas. Text stays crisp at every GUI scale.
- **Motion.** A frame-rate independent clock, analytic springs that keep their velocity when retargeted, interruptible and reversible keyframe timelines, easing curves and linear-light color interpolation. Reduced motion is part of every API.
- **Resource safety.** GPU textures are owned on the render thread and released on resize, resource reload and shutdown, and when nothing visible needs them.

FilaMCUI does not provide buttons, lists, layouts or screens. You compose those from shapes, text and motion.

<p>
  <img src="docs/images/typography.jpg" width="49%" alt="Inter typography, glass controls and a frame-time chart drawn with FilaMCUI">
  <img src="docs/images/demo.jpg" width="49%" alt="The FilaMCUI development demo with frosted panels, a chart and a texture">
</p>

## Requirements

| | Version |
|---|---|
| Minecraft | 26.3 |
| Fabric Loader | 0.20.1 or newer |
| Fabric API | 0.167.0+26.3 or newer |
| Java | 25 |
| Graphics | Minecraft's OpenGL and Vulkan backends |

FilaMCUI runs on the client only.

## Install in your mod

FilaMCUI is distributed as release JARs on [GitHub Releases](https://github.com/Venuss1337/filamcui/releases). Add the release download location as an Ivy repository and nest the library in your mod with Loom's `include`. Players then install only your mod.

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
    include 'dev.wiktorfila:filamcui:1.0.0'
}
```

Declare it in your `fabric.mod.json`:

```json
"depends": {
  "filamcui": ">=1.0.0"
}
```

Each release also provides a sources JAR and SHA-256 checksums. The library initializes itself through its own Fabric entrypoint. You don't need to register or start anything.

## Draw

Create a `Canvas` for the current frame in `Screen.extractRenderState` or in a Fabric `HudElement`. Coordinates are GUI units and colors are sRGB ARGB.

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

## Animate

Keep one `MotionClock` per interface and advance it once per frame. Springs ease toward a target and keep their momentum when the target changes.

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

## Documentation

- [Developer guide](docs/GUIDE.md): integration, materials, geometry, text, motion and resource management.
- [Architecture](docs/ARCHITECTURE.md): rendering pipeline, GPU ownership and package layout.
- [Performance](PERFORMANCE.md): measured rendering cost on OpenGL and Vulkan.
- [Changelog](CHANGELOG.md) and [releases](https://github.com/Venuss1337/filamcui/releases).

## Build from source

```bash
./gradlew build            # library, sources JAR and unit tests
./gradlew runDemo          # development client; press F8 for the demo
./gradlew runRenderingTest # world and resource lifecycle test
```

Use `gradlew.bat` on Windows with JDK 25. See [CONTRIBUTING.md](CONTRIBUTING.md) for the full workflow.

## License

FilaMCUI is released under the [MIT License](LICENSE). Copyright © 2026 Wiktor Fila. Third-party material used in development is listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
