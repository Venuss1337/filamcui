# Migrating from 1.0

FilaMCUI 2.0 adds a complete interface framework on top of the 1.0 rendering library. **The 1.0 API is unchanged**: `Canvas`, `Material`, `Typeface`, `TextStyle`, `Rect`, `Corners`, `GraphGeometry`, `MotionClock`, `Spring`, `Timeline`, `Easing` and `Colors` keep their packages, signatures and behaviour. Code written against 1.0 compiles and runs against 2.0.

## What changed

| Area | 1.0 | 2.0 |
|---|---|---|
| Scope | Drawing and motion primitives | Also layout, components, themes, state, input, focus, narration, screens, HUDs and navigation |
| Fonts | Bring your own | Inter is bundled and is the default; `Typeface.MINECRAFT` and `FontFamily` added |
| Text | One line per call | Also wrapped paragraphs with Unicode line breaking, truncation and per-run fallback (`TextBlock`), and an editor model (`TextEditor`) |
| Motion | `Spring`, `Timeline` | Also `AnimatedFloat`, `AnimatedColor`, composable `Animation`s, `Playback`, presets in `Motion`, and a global `MotionPreferences` reduced-motion switch |
| Colours | `Colors.interpolate` | Also `withAlpha`, `multiplyAlpha`, `lighten`, `darken`, `luminance` and WCAG `contrast` |
| Geometry | `Rect`, `Corners` | Also `Insets` |
| Screens | Your own `Screen` | `UiScreen`, `UiHud`, opt-in `ScreenReplacements` and `VanillaActions` |
| JAR contents | No fonts | Five Inter subsets, about 220 KB compressed |

Two mixins are added: a frame-boundary hook (as in 1.0) and an opt-in screen replacement hook on `Gui.setScreen`, which does nothing unless a mod registers a replacement.

## Moving a 1.0 screen to elements

You don't have to. Canvas-drawn screens keep working, and you can migrate one part at a time:

1. **Keep drawing, add elements.** Create a `UiRoot` for a region of your screen, call `frame` from `extractRenderState`, and forward input. Your canvas code draws around it.
2. **Wrap custom drawing in an element.** Move a canvas routine into a custom element's `paint` method; `context.canvas()` is the same `Canvas`, already positioned and clipped. The element then takes part in layout, hit testing and themes.
3. **Replace hand-made widgets.** Hover springs, hit rectangles and click handling become `button(...)`, `toggle()` and the like, with keyboard support and narration included.
4. **Switch the screen** to a `UiScreen` once most of it is elements.

Your materials map to style properties (`background`, `frost`, `grain`, `border`, `shadow`, `light`, `radius`); a custom slot or a derived theme carries your look across every component.

## Behaviour changes

None for the 1.0 API. Note that FilaMCUI now bundles fonts under `assets/filamcui/font/`; resource packs that override those paths change FilaMCUI's text.
