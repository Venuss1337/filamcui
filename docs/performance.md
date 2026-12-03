# Performance

FilaMCUI is designed so that an interface costs nothing when it isn't shown and little when it is. This page explains where time goes and how to keep it low. Measured rendering costs of the drawing layer are in [PERFORMANCE.md](../PERFORMANCE.md).

## What costs nothing

- **No interface open.** Without a `UiScreen` open or a visible `UiHud`, FilaMCUI does no per-frame work. The only hook that stays active is a map lookup when Minecraft changes screens, and only if a mod registered a replacement.
- **Hidden HUDs.** While `visibleWhen` is false, a HUD doesn't lay out, paint or advance its clock.
- **Frames without changes.** Layout runs only after something changed: a size, a text width, a child list, the window or the GUI scale. Otherwise the previous layout is reused.
- **Off-screen list rows.** Lists, tables and trees only create the rows in view plus a few beyond each edge, so ten thousand items cost about one screenful.
- **Frames without frost.** The backdrop blur runs only in frames that draw a frosted surface.

## What costs time

| Work | When | Cost |
|---|---|---|
| Painting | Every frame of a visible interface | Proportional to visible elements. Each element becomes a few GUI render states that Minecraft batches. |
| Watches, getters, bindings | Every frame, for attached elements that use them | One getter call and comparison each. |
| Layout | After changes | Proportional to the changed part of the tree; measurements are cached per element. |
| Style animation | While a state change animates | A few spring evaluations per moving property. |
| Frost | Once per frame that shows a frosted surface | A half-resolution downsample and one blur pass, shared by every frosted surface. |
| Text | First use of each glyph at each size | FreeType rasterisation into the shared atlas, then cached. |

## Guidelines

- **Keep HUDs unfrosted** (`Slots.HUD` already is), so the blur never runs during gameplay.
- **Use virtualized lists** (`list`, `table`, `tree`) for more than a few dozen rows, not `each` or a column of elements.
- **Keep getters cheap.** They run every frame. Don't do I/O, allocation-heavy formatting or registry scans in them; cache the result and update it when the source changes, or use `watch`.
- **Prefer stable widths for live numbers.** The `VALUE` role and Inter's tabular figures keep a reading's width constant when its digit count doesn't change, so the reading updates without relayout.
- **Animate visual properties** (`opacity`, `scale`, `translate`), which don't trigger layout, rather than sizes.
- **Build once.** `build()` runs once per screen. Changing content means changing state or adding and removing children, not rebuilding the tree.
- **Bound histories.** Use `SampleBuffer` for chart data: fixed memory, no allocation when adding.

## Measuring

`./gradlew runDemo -Pbenchmark -PgraphicsBackend=opengl` (or `vulkan`) runs the rendering benchmark described in [PERFORMANCE.md](../PERFORMANCE.md). The showcase's frame monitor example (F8, Examples, Frame monitor) shows live frame times of the game it runs in.

The framework layer (layout, state and component painting) has not yet been benchmarked with the harness; see [Limitations](limitations.md).
