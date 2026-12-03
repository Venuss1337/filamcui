# FilaMCUI

[![Build](https://github.com/Venuss1337/filamcui/actions/workflows/build.yml/badge.svg)](https://github.com/Venuss1337/filamcui/actions/workflows/build.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue)](LICENSE)

FilaMCUI is an interface framework for Minecraft 26.3 Fabric mods. It provides layout, components, themes, state, input, focus, narration and motion, and draws everything with Minecraft's own GUI renderer on OpenGL and Vulkan. There is no browser, web view or HTML: interfaces are Java objects.

![The FilaMCUI showcase over a Minecraft world: a sidebar of sections, a live frame-rate reading and an overview of the framework in frosted glass](docs/images/showcase-overview.jpg)

## Features

- **Layout.** Flexbox rows and columns with grow, shrink, wrap and baseline alignment; grids with fixed, automatic and flexible tracks, spans and responsive columns; stacks, anchors and absolute offsets; percentage and aspect-ratio sizing; momentum scrolling.
- **Components.** Buttons, switches, checkboxes, radios, sliders, range sliders, text and number fields, selects, combo boxes, key-binding and colour pickers, tabs, sidebars, navigators, breadcrumbs, virtualized lists, sortable tables, trees, charts, dialogs, menus, popovers, toasts, tooltips, progress, skeletons, and Minecraft items, player heads and formatted text.
- **Themes.** Semantic tokens and state-aware styles for every component part, with variants, per-instance overrides and themes for part of a tree. Four built-in themes: frosted glass, opaque graphite, light paper, and a pixel-font Minecraft look.
- **State.** Observable values, derived values, bindings to your own objects and keyed lists. Values owned by Minecraft or your config can be shown with plain getters.
- **Input and accessibility.** Pointer capture, keyboard focus with Tab order, full keyboard operation, Unicode-aware text editing with undo, and narration of the focused control.
- **Motion.** Interruptible springs and tweens on every state change, composable keyframe animations, and a framework-wide reduced-motion switch.
- **Minecraft integration.** Screens and HUDs from the same elements, and opt-in replacement of vanilla screens such as the title and pause menus.
- **Typography.** Inter is bundled and rasterised at the real pixel size for every GUI scale, with fallback to Minecraft's font for other scripts.

## A screen

```java
import static dev.wiktorfila.filamcui.components.Ui.*;

final class SettingsScreen extends UiScreen {
    SettingsScreen(Screen parent) {
        super(Component.literal("My mod settings"), parent);
    }

    @Override
    protected Element<?> build() {
        return panel(
            title("My mod"),
            separator(),
            row(column(text("Particles"), caption("Show effects around the player")).gap(2).grow(1),
                toggle().bind(() -> CONFIG.particles, value -> CONFIG.particles = value)),
            row(text("Volume").grow(1),
                slider(0, 1).bind(() -> CONFIG.volume, value -> CONFIG.volume = value).width(120)),
            row(spacer(), button("Done").variant(ButtonVariant.PRIMARY).onClick(this::close))
        ).gap(10).width(300).anchor(Anchor.CENTER);
    }
}
```

Open it with `minecraft.gui.setScreen(new SettingsScreen(minecraft.gui.screen()))`. Tab, Enter, Space and Escape work, the narrator reads each control, and the values stay in your own `CONFIG` object. See [Getting started](docs/getting-started.md).

## Screenshots

All of these are the same components in the in-game showcase and its example applications, captured by the showcase game test.

<p>
  <img src="docs/images/example-settings.jpg" width="49%" alt="A multi-page settings application with a sidebar, switches and a select">
  <img src="docs/images/example-dashboard.jpg" width="49%" alt="A frame monitor with live frame-rate statistics, a distribution and a frame-time chart">
</p>
<p>
  <img src="docs/images/example-menu.jpg" width="49%" alt="A redesigned title menu over the world, with the player's head and a continue-playing card">
  <img src="docs/images/example-craft.jpg" width="49%" alt="A server browser in the Craft theme: Minecraft's pixel font and square stone-like controls">
</p>
<p>
  <img src="docs/images/theme-paper.jpg" width="49%" alt="The controls section in the light Paper theme">
  <img src="docs/images/theme-graphite.jpg" width="49%" alt="The controls section in the opaque Graphite theme">
</p>

## Requirements

| | Version |
|---|---|
| Minecraft | 26.3 |
| Fabric Loader | 0.20.1 or newer |
| Fabric API | 0.167.0+26.3 or newer |
| Java | 25 |

FilaMCUI runs on the client only.

## Install

Releases are published on [GitHub Releases](https://github.com/Venuss1337/filamcui/releases). Add the release location as an Ivy repository and nest the library with Loom's `include`:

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

and add `"filamcui": ">=1.0.0"` to `depends` in `fabric.mod.json`. Version 2.0, which this README describes, is not released yet; until then, build it from source.

## Documentation

- [Documentation index](docs/README.md): getting started, concepts, every component, layout, styling, themes, state, events, navigation, animation, custom components, HUDs, vanilla integration, performance and troubleshooting.
- [Architecture](docs/ARCHITECTURE.md), [migration from 1.0](docs/migration.md) and [limitations](docs/limitations.md).
- [Rendering measurements](PERFORMANCE.md) and the [changelog](CHANGELOG.md).
- [`llms.txt`](llms.txt): a compact map of the API for tools and assistants.

## The showcase

```bash
./gradlew runDemo            # development client; press F8 for the showcase
./gradlew runShowcaseTest    # captures screenshots of every section into run/showcase-test/screenshots
```

The showcase demonstrates every component in each theme, with live data from the running game where it can. Its source in `src/dev` uses only the public API.

## Build from source

```bash
./gradlew build              # library, sources JAR, unit tests and the development source set
./gradlew runRenderingTest   # world, disconnect, idle and resource-reload lifecycle test
```

Use JDK 25. On Windows, use `gradlew.bat`. See [CONTRIBUTING.md](CONTRIBUTING.md).

## Used by

[FilaScope](https://github.com/Venuss1337/filascope), a performance profiler for Minecraft, whose interface set the visual direction of FilaMCUI's default theme.

![FilaScope's frosted glass interface over the title screen panorama](docs/images/filascope-glass.jpg)

## License

FilaMCUI is released under the [MIT License](LICENSE). Copyright © 2026 Wiktor Fila. Inter is © The Inter Project Authors, under the SIL Open Font License 1.1. Third-party material is listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
