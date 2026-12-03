# HUDs

`UiHud` draws an element tree as part of Minecraft's in-game HUD: a status panel, a minimap frame, live readings. It uses the same components, layout, themes and state as screens.

```java
static void registerHud() {
    SampleBuffer frames = new SampleBuffer(90);
    UiHud.register(Identifier.fromNamespaceAndPath("yourmod", "frame_rate"), () -> column(
            row(text(() -> String.valueOf(Minecraft.getInstance().getFps())).role(TextRole.HEADLINE), label("FPS"))
                .gap(4).align(Align.BASELINE),
            sparkline(frames).size(96, 14)
        ).gap(3).styleSlot(Slots.HUD).anchor(Anchor.TOP_LEFT).margin(8)
            .watch(() -> Minecraft.getInstance().getFrameTimeNs(), nanos -> frames.add(nanos / 1e6f)))
        .visibleWhen(() -> showHud);
}
```

Call `register` once, from your client initializer.

## Behaviour

- The content fills the screen. Position it with `anchor`, `left`, `top`, `right` and `bottom`.
- The tree is built on first display and kept for the session.
- While `visibleWhen` is false, nothing runs: no layout, no painting, no clock. The condition is checked once per frame, so it can follow a setting or a key toggle.
- A HUD doesn't take input. It draws in the HUD layer just below the chat, under screens, and F1 hides it with the rest of the HUD.
- `theme(Theme)` sets its theme. The default is `Themes.defaultTheme()`.

## Keep it cheap

A HUD is visible during gameplay, so it runs every frame of the game.

- **Don't use frost.** A frosted surface adds a downsample and blur of the whole scene to every frame. `Slots.HUD` is clear glass in every built-in theme; keep custom HUD styles at `frost(0)`.
- Read live values with getters or `watch`; both are a comparison per frame. Avoid string formatting in getters that run when nothing changed if you can return a cached value.
- Use `SampleBuffer` for histories: it never allocates when adding.
- Layout only runs when something changed size. Text whose width changes every frame (a millisecond reading) re-lays out its row each frame; give such text a fixed `width` or use the `VALUE` role's tabular figures with a fixed number of digits to keep layout still.

See [Performance](performance.md).
