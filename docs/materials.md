# Materials

Every box FilaMCUI draws, from a panel to a switch thumb, is one rounded rectangle drawn by a single shader: fill, border, shadow, grain, key light and optional frost come from the same signed-distance calculation, anti-aliased at every GUI scale. Styles describe these properties; the renderer turns them into a `Material`.

## Properties

| Property | Effect |
|---|---|
| Fill | A solid colour or a linear gradient at any angle. |
| Border | Drawn inside the edge, so it never changes the box's size. |
| Shadow | A soft shadow with blur, offset and colour, drawn behind the box in the same pass. |
| Grain | Film grain fixed to screen pixels, so it doesn't crawl while surfaces move. Hides banding in dark gradients. |
| Key light | A light from above: the upper rim brightens, the lower rim dims, and a thin sheen sits inside the top edge. It costs nothing extra. |
| Frost | Mixes in the blurred scene behind the interface: frosted glass. |
| Radius | Per-corner radii, capped at half the shorter side. |

## Frosted glass

Frosted surfaces show the world, or the title panorama, as it was before the interface was drawn, blurred. The blur is computed **once per frame** for the whole screen, at half resolution, the first time a frosted surface is drawn, and every other frosted surface reuses it. A frame without frosted surfaces skips the work entirely.

Consequences worth knowing:

- Frost shows the **scene**, not other interface elements. A frosted panel over another frosted panel shows the world, not the panel beneath. That's why themes only frost top-level panels; controls, popovers and menus use translucent or solid fills.
- Keep HUDs unfrosted. A HUD is visible during gameplay, and frost would add the blur pass to every frame. `Slots.HUD` is clear glass for this reason.
- `Surfaces.Treatment.CLEAR` gives a theme tinted glass without blur, which is cheaper and steadier over busy scenes; `SOLID` gives opaque panels.

## In styles

Styles expose every material property (see [Styling](styling.md)), so most code never builds a `Material`. A theme's `Surfaces` token sets frost, grain, light and shadow depth for its slots, so switching a theme between frosted, clear and solid changes every panel at once.

## Drawing directly

With a `Canvas` or in a custom component's `paint`, you can draw a surface with any material:

```java
static final Material TINTED_GLASS = new Material(
    new Material.Gradient(0x99203040, 0xCC101820, 112), 1, 0.9f, 0.2f,
    new Material.Border(0.5f, 0x40FFFFFF), new Material.Shadow(18, 0, 6, 0x80000000), 0.8f);
```

`new Material(fill, opacity, frost, grain, border, shadow, light)`. `Material.solid(argb)` makes an opaque surface; `withOpacity` and `withFrost` derive variants. Draw it with `context.surface(rect, corners, material)` in `paint`, or `canvas.surface(...)` with the low-level API. See [Custom rendering](custom-rendering.md).
