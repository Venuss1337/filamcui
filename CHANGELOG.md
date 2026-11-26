# Changelog

All notable changes are listed here. The project follows [Semantic Versioning](https://semver.org/).

## [1.0.0] - 2026-11-27

First release for Minecraft 26.3 with Fabric.

### Rendering

- `Canvas`, a frame-local drawing API on Minecraft's GUI extraction pipeline.
- Rounded rectangles with independent corners, borders, gradients, shadows and grain, antialiased in the shader.
- Materials with an optional key light and frosted glass that shares one half-resolution blur of the world or panorama per frame.
- Antialiased lines and polylines with mitred joins, filled plot areas, and batched pixel-snapped rectangles for charts.
- Clipping and scoped translation, scale and opacity. Images from Minecraft-managed textures.

### Typography

- `Typeface` and `TextStyle`: TrueType text rasterized by FreeType at the current GUI scale, with pixel snapping, kerning, a shared glyph atlas and fallback to Minecraft's font.

### Animation

- `MotionClock`, analytic `Spring`s that preserve velocity when retargeted, `Timeline` keyframes with delay, reversal and cancellation, `Easing` curves and linear-light `Colors.interpolate`. Reduced-motion support throughout.

### Resource management

- Render-thread ownership of backdrop textures and glyph pages, with release on idle, resize, resource reload and shutdown.

[1.0.0]: https://github.com/Venuss1337/filamcui/releases/tag/v1.0.0
