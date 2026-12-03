# Agent instructions

FilaMCUI is a native interface framework for Minecraft 26.3 Fabric client mods: layout, components, themes, state, input, focus, narration, motion, screens and HUDs, drawn with Minecraft's own GUI pipeline. This file is the single source of guidance for automated contributors; `CLAUDE.md` imports it.

## Layout

- `src/main/java/dev/wiktorfila/filamcui/`: public API in `components`, `screen`, `ui`, `style`, `layout`, `state`, `animation`, `text`, `render` and `geometry`. Implementation in `internal`, `mixin` and `client`. Lower layers never depend on higher ones; `layout`, `state`, `animation`, `geometry` and the text models don't depend on Minecraft. See `docs/ARCHITECTURE.md`.
- `src/main/resources/assets/filamcui/`: shaders (`shaders/core/`) and the bundled Inter subsets (`font/`, licence in `META-INF/licenses/`).
- `src/test/`: JUnit tests. Layout algorithms are tested through `TestNode`; UI behaviour through `UiRoot.headless`.
- `src/dev/`: the showcase (`demo/showcase`), the 1.0 rendering demo and benchmark, the client game tests (`ShowcaseTest`, `RenderingTest`) and the compiled documentation examples (`demo/docs`, `DocumentationExamples.java`). Excluded from the release JAR.
- `docs/`: user documentation, indexed by `docs/README.md`. `llms.txt` maps it for tools.

## Commands

Use JDK 25 and the Gradle wrapper (`gradlew.bat` on Windows; in Git Bash use `./gradlew`).

- `./gradlew build`: compile, unit tests, the development source set (showcase and doc examples), JAR and sources JAR.
- `./gradlew runShowcaseTest`: opens every showcase section, theme and example and saves screenshots to `run/showcase-test/screenshots`. Needs a graphical session. Add `-PgraphicsBackend=vulkan` for Vulkan.
- `./gradlew runRenderingTest`: world, disconnect, idle-eviction and reload lifecycles.
- `./gradlew runDemo`: development client. F8 opens the showcase, F9 the rendering demo, F10 toggles the example HUD. `-Pbenchmark -PgraphicsBackend=opengl|vulkan` runs the benchmark.

## Rules

- Add library capabilities when a concrete need calls for them: a showcase example, FilaScope, or another consuming mod. Every public type, and every public method whose behaviour isn't obvious from its name, gets Javadoc that explains behaviour and intent.
- Write code for human maintainers: descriptive names, small focused methods, comments that explain why rather than restate what. No placeholder or dead code.
- Components read colours, sizes, radii, fonts and motion from the theme. No literal colours in components, and no global mutable theme state; `MotionPreferences` is the only global switch.
- Every interactive component works with the keyboard, exposes a narration role and value, and respects reduced motion.
- Elements and `State` are client-thread only. Watches poll; element subscriptions close on detach. Nothing may run per frame when no interface is shown.
- Base motion on elapsed time. Preserve interruption, retargeting and reduced-motion behaviour.
- Use Minecraft's GUI extraction path and RenderPearl abstractions. Keep mixins at the precise boundaries they need. GPU objects are owned on the render thread; every allocation needs a release path on reload, resize, shutdown and creation failure, plus a test.
- Glass, blur and grain stay optional. Share the backdrop capture across surfaces; don't add per-surface passes. Keep HUD styles unfrosted.
- Fix bugs at their cause and add a regression test that names the bug.
- Code quoted in documentation lives in `src/dev/.../demo/docs` or `DocumentationExamples.java` so it compiles. Update both together. Public API changes update the relevant docs page, `llms.txt` and `CHANGELOG.md`.
- Run `build` for every change. Run `runShowcaseTest` and inspect screenshots for visual changes, `runRenderingTest` for lifecycle changes, and compare OpenGL with Vulkan for shader changes. Record measurement conditions in `PERFORMANCE.md` for performance claims.
- Keep demos, diagnostics and test assets in `src/dev`. Don't commit `run/`, `build/`, screenshots outside `docs/images`, or IDE state.
