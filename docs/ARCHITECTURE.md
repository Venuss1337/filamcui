# Architecture

FilaMCUI adds drawing primitives to Minecraft's GUI extraction pipeline. Minecraft still compiles the shaders, batches the vertices and submits the draws. The library supplies render pipelines, GUI element states and a small amount of GPU state that it owns.

## Frame flow

1. During GUI extraction, a `Canvas` converts each call into an immutable or frame-owned `GuiElementRenderState`. The pose matrix and scissor are copied, and Canvas culls each element against the current clip and viewport.
2. Minecraft batches the states by pipeline and texture, then calls `buildVertices` on each.
3. A narrow mixin at the head of `GuiRenderer.prepare` marks the frame boundary. The backdrop resets there, and the glyph atlas records whether text was drawn.
4. The first frosted surface's `textureSetup()` downsamples the main render target and runs one blur pass before GUI drawing. Later frosted surfaces in the same frame reuse those textures.

## Pipelines and shaders

| Pipeline | Shaders | Purpose |
|---|---|---|
| `filamcui:pipeline/surface` | `surface.vsh/fsh` | Signed-distance rounded rectangles: fill, border, grain, key light and shadow falloff. |
| `filamcui:pipeline/glass` | `surface` with `FROSTED` | The same, mixing in the scene and blurred scene. |
| `filamcui:pipeline/stroke` | `stroke.vsh/fsh` | Antialiased strokes from a quad strip, with coverage from the distance across the line. |
| `filamcui:pipeline/glyph` | vanilla `position_tex_color` + `glyph.fsh` | Single-channel glyph coverage, with a correction for sRGB-space blending. |
| `filamcui:pipeline/mesh` | vanilla GUI | Filled plot areas and batched rectangles. |
| `filamcui:pipeline/downsample`, `blur` | vanilla `screenquad` + `background.fsh` | The shared frosted backdrop. |

Surfaces and strokes use premultiplied blending and derivative-based antialiasing, so edges stay crisp at every GUI scale and under transforms.

## GPU ownership

GPU resources are owned on the render thread by `Backdrop` and `GlyphAtlas`. `FilaMcUiClient` registers a resource reload listener and a client-stopping hook that release both. A resize replaces the backdrop pair only after the new pair has been created. Allocation failures close partially created resources before rethrowing. `SizedResource` and `ShelfPacker` are covered by unit tests. `runRenderingTest` covers world joins, disconnects, idle eviction and resource reload.

## Source layout

```text
src/main/java/dev/wiktorfila/filamcui/
├── render/     Canvas, Material              public
├── text/       Typeface, TextStyle           public
├── geometry/   Rect, Corners, GraphGeometry  public
├── animation/  MotionClock, Spring, Timeline, Easing, Colors   public
├── internal/   render states, pipelines, backdrop, fonts, glyph atlas
├── mixin/      GuiRenderer frame and disposal boundaries
└── client/     Fabric entrypoint
src/main/resources/assets/filamcui/shaders/core/   GLSL
src/test/       JUnit tests for math, geometry and ownership
src/dev/        demo, benchmark, rendering game test and documentation examples (not shipped)
```

## Design constraints

- Motion and geometry math is independent of Minecraft where practical, so it can be unit tested.
- Animation is based on elapsed time, and every animation can be interrupted and retargeted.
- Glass, blur and grain are optional. Frost is the only effect that needs an extra pass, and that pass is shared.
- The public API grows from concrete needs. Widgets, layout and art direction belong to consuming mods.
