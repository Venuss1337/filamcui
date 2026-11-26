# Contributing to FilaMCUI

Thanks for helping. Bug reports, fixes, documentation and focused rendering or animation improvements are welcome.

## Scope

FilaMCUI draws and animates. Proposals for widgets, layout systems or screen frameworks are out of scope. Build those in your mod on top of the library. New primitives should come from a real use in a consuming mod. Please explain that use in the issue or pull request.

## Set up

1. Install JDK 25.
2. Clone the repository and run `./gradlew build` (`gradlew.bat build` on Windows).
3. Run `./gradlew runDemo` and press F8 to see the demo.

## Before opening a pull request

- `./gradlew build` passes. It runs the unit tests and compiles the development source set, including the documentation examples.
- Lifecycle or GPU resource changes also pass `./gradlew runRenderingTest`.
- Shader changes are checked on both backends: `./gradlew runDemo -PgraphicsBackend=opengl` and `-PgraphicsBackend=vulkan`.
- Public API changes update `docs/GUIDE.md`, `DocumentationExamples.java` and `CHANGELOG.md`.
- Performance claims come with measured conditions in `PERFORMANCE.md`.
- Commits are focused and contain no generated output, `run/` directories or IDE files.

## Code style

- Follow the existing style: four-space indentation, `final` classes where possible, records for values and short Javadoc on public types.
- Validate arguments at the public boundary and fail with clear messages.
- Avoid per-frame allocation in hot paths where a reusable buffer is simple.

## AI-assisted contributions

Contributions written with AI tools are welcome and are reviewed like any other. Understand and test what you submit. Make sure it compiles against the real API and follows the rules in [AGENTS.md](AGENTS.md). Pull requests that can't be verified won't be merged.

## License

By contributing, you agree that your contribution is licensed under the [MIT License](LICENSE).
