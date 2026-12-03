# Changelog

All notable changes are listed here. The project follows [Semantic Versioning](https://semver.org/).

## [Unreleased] - 2.0.0

FilaMCUI becomes an interface framework. The 1.0 rendering and motion API is unchanged; see [migrating from 1.0](docs/migration.md).

### Framework

- A retained element tree (`Element`, `UiRoot`) with a frame loop that lays out only after changes, paints every frame, and hit-tests against what was painted.
- Layout: flexbox rows and columns (grow, shrink, basis, wrap, gap, justify, align, baseline), grids (fixed, automatic and flexible tracks, spans, automatic placement, responsive columns), stacks, anchors and absolute offsets, percentage and aspect-ratio sizing, min and max sizes, visibility, and momentum scroll views.
- Components: buttons in six variants and three sizes, switches, checkboxes, radio groups, segmented controls, chips, selects, sliders, range sliders, text, number and combo fields, key-binding and colour pickers, form fields, tabs, tab views, sidebars, page switchers, navigators, breadcrumbs, pagination, disclosures, virtualized lists, sortable tables, trees, key-value lists, line and bar charts, progress bars, spinners, skeletons, callouts, empty states, dialogs, menus, context menus, popovers, toasts, tooltips, badges, avatars, key caps, images, icons (55 vector icons), items, player heads and Minecraft text, with the `Ui` factory for all of them.
- Themes: semantic colour, typography, spacing, shape, size, surface and motion tokens; slot styles with hover, focus, press, selected, checked, error and disabled layers that animate; variants, per-instance overrides, custom slots and themes for part of a tree. Built-in themes `FILA` (default), `GRAPHITE`, `PAPER` and `CRAFT`.
- State: `State`, `Observable.map` and `combine`, `ListState`, bindings to getters and setters, keyed `each`, `when` and `async` content.
- Input: pointer capture and bubbling, keyboard focus with Tab order and a keyboard-only focus ring, focus scopes in modal dialogs, Unicode-aware text editing with word movement, selection, clipboard and undo, and narration of the focused element.
- Motion: `AnimatedFloat`, `AnimatedColor`, composable `Animation`s (tweens, keyframes, sequences, delays, repeats, reversal, alternation), `Playback`, `Motion` presets and the global `MotionPreferences` reduced-motion switch.
- Minecraft integration: `UiScreen`, `UiHud`, opt-in `ScreenReplacements` for vanilla screens with `VanillaActions`, item and player-head components.
- Typography: Inter is bundled (Regular, Medium, SemiBold, Display Light and Display Regular subsets) under the SIL Open Font License; `FontFamily`, `FontWeight`, `Typeface.MINECRAFT`, paragraph layout with Unicode line breaking and ellipsis (`TextBlock`), and per-run fallback to Minecraft's font for characters Inter doesn't cover.
- Geometry and colour helpers: `Insets`; `Colors.withAlpha`, `multiplyAlpha`, `lighten`, `darken`, `luminance` and `contrast`.

### Development

- An in-game showcase (F8 in the development client) with every component, the four themes and four example applications, and a client game test that captures screenshots of it.
- Documentation for every part of the framework under `docs/`, with compiled examples, and `llms.txt`.
- The shaders document how their values are packed; their output is unchanged.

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
