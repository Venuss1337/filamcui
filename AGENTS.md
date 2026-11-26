# Agent instructions

FilaMCUI is a rendering and animation library for Minecraft 26.3 Fabric client interfaces. It is not a component framework. Screens, widgets, layout, input handling and art direction belong to consuming mods.

## Layout

- `src/main/java/dev/wiktorfila/filamcui/`: public API in `render`, `text`, `geometry` and `animation`. Implementation in `internal`, `mixin` and `client`.
- `src/main/resources/assets/filamcui/shaders/core/`: GLSL for surfaces, strokes, glyphs and the backdrop.
- `src/test/`: isolated JUnit tests.
- `src/dev/`: demo, benchmark, rendering game test and `DocumentationExamples.java`. It is excluded from the release JAR.
- `docs/`: developer guide and architecture.

## Commands

Use JDK 25 and the Gradle wrapper (`gradlew.bat` on Windows).

- `./gradlew build`: compile, run unit tests, compile the dev source set, build the JAR and sources JAR.
- `./gradlew runRenderingTest`: Fabric client game test for world, disconnect, idle eviction and reload lifecycles. Needs a graphical session.
- `./gradlew runDemo`: development client. F8 opens the demo. Add `-Pbenchmark -PgraphicsBackend=opengl|vulkan` for the benchmark.

## Rules

- Add public API only for a concrete need in a consuming mod. Keep geometry and motion math independent of Minecraft where practical, and unit test it.
- Use Minecraft's GUI extraction path and RenderPearl abstractions. Keep mixins at the precise frame and disposal boundaries they need.
- GPU objects are owned on the render thread. Every allocation needs a release path on reload, resize, shutdown and creation failure, plus a test.
- Glass, blur and grain stay optional. Share the backdrop capture across surfaces. Don't add per-surface passes.
- Base motion on elapsed time. Preserve interruption, retargeting and reduced-motion behavior.
- Keep README and `docs/GUIDE.md` examples in `DocumentationExamples.java` so they compile.
- Run `build` for every change. Run `runRenderingTest` for lifecycle changes. Compare OpenGL and Vulkan for shader changes. Record measurement conditions in `PERFORMANCE.md` for performance claims.
- Keep demos, diagnostics and test assets in `src/dev`. Don't commit `run/`, `build/` or IDE state.
