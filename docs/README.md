# FilaMCUI documentation

FilaMCUI is a native interface framework for Minecraft 26.3 Fabric mods: layout, components, themes, state, input, motion and screen integration, drawn with Minecraft's own GUI renderer. Everything here applies to client-side mods.

Code on these pages is compiled with the project. It lives in [`src/dev/java/dev/wiktorfila/filamcui/demo/docs`](../src/dev/java/dev/wiktorfila/filamcui/demo/docs) and [`DocumentationExamples.java`](../src/dev/java/dev/wiktorfila/filamcui/demo/DocumentationExamples.java).

## Start here

1. [Getting started](getting-started.md): add the dependency and build a first screen.
2. [Core concepts](concepts.md): elements, the frame, units, ownership and threading.
3. [Components](components.md): every built-in component, with its options and keyboard behaviour.

## Building interfaces

| Page | Covers |
|---|---|
| [Screens](screens.md) | `UiScreen`: building, opening, closing, pausing, backgrounds and lifecycle. |
| [Layout](layout.md) | How sizing works: constraints, fixed and percentage sizes, min and max, aspect ratio, visibility, scrolling. |
| [Flex](flex.md) | Rows and columns: gap, justify, align, grow, shrink, basis and wrapping. |
| [Grid](grid.md) | Tracks, gaps, spans, explicit and automatic placement, responsive columns. |
| [Absolute and stacked](absolute.md) | Stacks, anchors, offsets, z-order and how overlays are placed. |
| [Navigation](navigation.md) | Sidebars, tabs, page switching, drill-down with a navigator, and screen-to-screen flow. |
| [HUDs](hud.md) | In-game overlays built from the same elements. |
| [Vanilla integration](vanilla-integration.md) | Opt-in replacement of vanilla screens and the actions they need. |

## Look and feel

| Page | Covers |
|---|---|
| [Styling](styling.md) | Slots, style sets, interaction states, variants, per-instance overrides and precedence. |
| [Themes](themes.md) | Tokens, the four built-in themes, deriving and building themes, themes for part of a tree. |
| [Typography](typography.md) | Inter, text roles, wrapping, truncation, fallback, Minecraft text and fonts of your own. |
| [Materials](materials.md) | Glass, gradients, borders, shadows, grain, light and the shared frosted backdrop. |

## Behaviour

| Page | Covers |
|---|---|
| [State](state.md) | `State`, derived values, bindings to your own objects, lists, asynchronous data and cleanup. |
| [Events and input](events.md) | Pointer, wheel, keyboard and text input, focus, tooltips, accessibility and narration. |
| [Animation](animation.md) | Springs, tweens, keyframes, sequences, playbacks, interruption and reduced motion. |

## Going further

| Page | Covers |
|---|---|
| [Custom components](custom-components.md) | Composing components, drawing your own, input, focus, styling slots and containers. |
| [Custom rendering](custom-rendering.md) | The low-level `Canvas`, `Typeface`, springs and timelines, for drawing outside the element tree. |
| [Performance](performance.md) | What costs time, what is free, and how to keep interfaces cheap. |
| [Resources](resources.md) | GPU objects, fonts, textures and items: who owns them and when they are released. |
| [Troubleshooting](troubleshooting.md) | Common problems and their causes. |
| [Migrating from 1.0](migration.md) | What changed for code written against the rendering library. |
| [Limitations](limitations.md) | What is not supported yet. |
| [Architecture](ARCHITECTURE.md) | How the framework is built: packages, frame flow, rendering pipeline. |
