# Contributing to FilaMCUI

Thanks for helping. Bug reports, fixes, documentation, components, themes and rendering or animation improvements are welcome.

## Scope

FilaMCUI is a general interface framework for Minecraft mods. New components and capabilities should come from a real use: a consuming mod, or an example in the showcase. Please explain that use in the issue or pull request. Application-specific widgets that only one mod needs belong in that mod, built on the public API.

## Set up

1. Install JDK 25.
2. Clone the repository and run `./gradlew build` (`gradlew.bat build` on Windows).
3. Run `./gradlew runDemo` and press F8 to open the showcase.

## Before opening a pull request

- `./gradlew build` passes. It runs the unit tests and compiles the development source set, including the showcase and the documentation examples.
- Visual changes are checked with `./gradlew runShowcaseTest`; look at the screenshots in `run/showcase-test/screenshots`.
- Lifecycle or GPU resource changes also pass `./gradlew runRenderingTest`.
- Shader changes are checked on both backends: add `-PgraphicsBackend=vulkan` to the showcase test or `runDemo` and compare with OpenGL.
- Public API changes update the relevant page under `docs/`, the compiled examples in `src/dev/.../demo/docs`, `llms.txt` and `CHANGELOG.md`.
- Bug fixes come with a regression test where the behaviour can be tested without the game.
- Performance claims come with measured conditions in `PERFORMANCE.md`.
- Commits are focused and contain no generated output, `run/` directories or IDE files.

## Code style

- Follow the existing style: four-space indentation, `final` classes where possible, records for values, and Javadoc on public types and methods that explains behaviour.
- Name things for what they mean, keep methods focused, and write comments that explain why. Components take colours, sizes and motion from the theme, work with the keyboard and describe themselves to the narrator.
- Validate arguments at the public boundary and fail with clear messages.
- Avoid per-frame allocation in hot paths where a reusable buffer is simple.

## AI-assisted contributions

Contributions written with AI tools are welcome and are reviewed like any other. Understand and test what you submit. Make sure it compiles against the real API and follows the rules in [AGENTS.md](AGENTS.md). Pull requests that can't be verified won't be merged.

## License

By contributing, you agree that your contribution is licensed under the [MIT License](LICENSE).
