# Architecture

FilaMCUI is a retained-mode interface framework built on Minecraft's own GUI pipeline. Minecraft still compiles the shaders, batches vertices and submits draws on OpenGL and Vulkan; FilaMCUI supplies the element tree, layout, styling, input handling and a set of render pipelines and GUI render states.

## Layers

```text
screen       UiScreen, UiHud, ScreenReplacements, VanillaActions      Minecraft integration
components   Button, ListView, Dialog, ... and the Ui factory          what applications use
ui           Element, UiRoot, PaintContext, Overlay, input events      the element tree and frame loop
style        Theme, Themes, Slot, StyleSet, tokens                     appearance
layout       FlexLayout, GridLayout, StackLayout, AbsoluteLayout       pure layout algorithms
state        State, Observable, ListState, Binding                     observable values
render       Canvas, Material                                          drawing (the 1.0 API)
text         Typeface, TextStyle, FontFamily, TextBlock, TextEditor    typography and editing models
animation    AnimatedFloat, Animation, Playback, Spring, Timeline      motion
geometry     Rect, Corners, Insets, GraphGeometry                      values
internal     render states, pipelines, backdrop, fonts, glyph atlas    implementation, not API
mixin        frame boundary, screen replacement                        implementation
```

Each layer depends only on layers below it. `layout`, `state`, `animation`, `geometry` and the text models don't touch Minecraft, so they are tested with plain JUnit.

## The frame

`UiRoot` drives one tree. `UiScreen` calls it from `extractRenderState`; `UiHud` from a Fabric HUD element.

1. **Clock.** The root's motion clock advances by elapsed time; gaps over 250 ms are skipped.
2. **Updates.** Elements registered for frames run `onFrame`: watches compare their values, bound controls read their getters, playbacks advance.
3. **Layout**, if the tree or the viewport changed. `markLayoutDirty` marks the path from an element to the root and clears measurement caches on it; untouched subtrees reuse their cached measurements (two entries per element, keyed by constraints).
4. **Hover** is updated against the previous paint record.
5. **Paint.** The tree is painted depth first with a `PaintContext` that carries the running offset, opacity, clip and theme. Each painted element appends its screen rectangle and clip to the **paint record**. Overlays paint after the tree, then tooltips.

Input events between frames hit-test the paint record from the end, so the result is exactly what the player saw: topmost first, respecting clips, transforms, z-index and modal overlays.

## Layout

Layout uses box constraints. `Element.measure(constraints)` applies the element's own size settings (`BoxSizing`), measures content inside its padding and caches the result; `place` stores the final rectangle and arranges children if needed. Containers delegate to the algorithms in `layout`, which operate on the `LayoutNode` interface:

- `FlexLayout`: CSS flexbox's "resolve flexible lengths" with freezing, wrapping, baseline alignment and two deliberate differences (growing children shrink first; text keeps its height in columns).
- `GridLayout`: fixed, automatic and flexible tracks, spans, sparse auto-placement and responsive columns.
- `StackLayout` and `AbsoluteLayout`: layering, anchors and offsets.

## Styling

`Theme` holds tokens and resolves a `StyleSet` per `Slot`: the slot's default (computed from tokens by `DefaultStyles`), then the theme's edits. An element's `StylePart` merges its instance override on top, resolves the style for its current interaction states, and animates each property towards it on the theme's quick spring, producing the `Material` the renderer draws.

## Rendering

Painting turns into `Canvas` calls. `Canvas` converts each call into an immutable `GuiElementRenderState`, copying the pose and scissor and culling against the current clip. Minecraft's `GuiRenderState` batches them by pipeline and texture and calls `buildVertices`.

| Pipeline | Shaders | Purpose |
|---|---|---|
| `filamcui:pipeline/surface` | `surface.vsh/fsh` | Signed-distance rounded rectangles: fill, border, grain, key light and shadow falloff. |
| `filamcui:pipeline/glass` | `surface` with `FROSTED` | The same, mixing in the scene and blurred scene. |
| `filamcui:pipeline/stroke` | `stroke.vsh/fsh` | Antialiased strokes from a quad strip. |
| `filamcui:pipeline/glyph` | vanilla `position_tex_color` + `glyph.fsh` | Glyph coverage with a correction for sRGB-space blending. |
| `filamcui:pipeline/mesh` | vanilla GUI | Filled plot areas and batched rectangles. |
| `filamcui:pipeline/downsample`, `blur` | vanilla `screenquad` + `background.fsh` | The shared frosted backdrop. |

The shaders document how values are packed into Minecraft's vertex attributes. Surfaces and strokes use premultiplied blending and derivative-based antialiasing, so edges stay crisp at every GUI scale and under transforms.

A mixin at the head of `GuiRenderer.prepare` marks the frame boundary: the backdrop resets, and the glyph atlas records whether text was drawn. The first frosted surface of a frame downsamples the main render target and runs one blur pass; later frosted surfaces reuse the result.

## GPU ownership

`Backdrop` and `GlyphAtlas` own all GPU objects, on the render thread. `FilaMcUiClient` registers a resource reload listener and a client-stopping hook that release them. A resize replaces the backdrop pair only after the new pair exists, and allocation failures release partially created objects before rethrowing. `SizedResource` and `ShelfPacker` are unit tested; `runRenderingTest` covers world joins, disconnects, idle eviction and resource reload.

## Screen replacement

`GuiScreenReplacementMixin` modifies the argument of `Gui.setScreen` at its head and where the screen is stored, passing it through `ScreenReplacements.apply`. With no registrations this is a map lookup; replacements apply to exact classes only.

## Source layout

```text
src/main/java/dev/wiktorfila/filamcui/       the library (packages above)
src/main/resources/assets/filamcui/          shaders and bundled Inter fonts
src/test/                                    JUnit tests: layout, state, animation, style, text, ui, rendering math
src/dev/                                     showcase, rendering demo, benchmark, game tests, compiled doc examples
docs/                                        documentation
```

`src/dev` is excluded from the release JAR. Its `ShowcaseTest` and `RenderingTest` are Fabric client game tests.

## Design constraints

- Motion is based on elapsed time and every animation can be interrupted and retargeted. Reduced motion is honoured everywhere.
- Glass, blur and grain are optional. Frost is the only effect that needs an extra pass, and that pass is shared per frame.
- Nothing runs when no interface is shown. Layout runs only after changes.
- No global mutable theme. Themes are values passed to roots and subtrees.
- The public API grows from concrete needs, demonstrated in the showcase or a consuming mod such as FilaScope.
