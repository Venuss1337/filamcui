# Screens

`UiScreen` is a Minecraft `Screen` whose content is an element tree.

```java
static final class SettingsScreen extends UiScreen {
    SettingsScreen(Screen parent) {
        super(Component.literal("My mod settings"), parent);
    }

    @Override
    protected Element<?> build() {
        return panel(...).width(300).anchor(Anchor.CENTER);
    }
}
```

Open it with `Minecraft.getInstance().gui.setScreen(new SettingsScreen(current))`, where `current` is the screen to return to, or `null` to return to the game.

## Lifecycle

| Moment | What happens |
|---|---|
| First open | `build()` runs once. The root is created with the screen's theme, and the content fades and rises in. |
| Resize or GUI scale change | The same tree is laid out again. Nothing is rebuilt, so scroll positions, text and selections survive. |
| Another screen opens on top | The tree is detached: watches, subscriptions and animations stop. |
| Coming back | The tree is attached again, with its state intact. |
| Close (`close()`, Escape) | The exit animation plays, then the parent screen opens. The root is disposed. |

`build()` runs before the screen is visible, on the client thread. Don't do slow work there: start it in the background and show it with `Ui.async`.

## Settings

Call these in the constructor.

| Method | Default | Effect |
|---|---|---|
| `setTheme(Theme)` | `Themes.defaultTheme()` | The theme of the whole screen. Can also be changed later, for a live theme switcher. |
| `setPausesGame(boolean)` | `true` | Whether a singleplayer game pauses while the screen is open. Live dashboards usually pass `false`. |
| `setBackgroundDim(boolean)` | `true` | Dims the world or panorama with the theme's backdrop colour. |
| `setAnimated(boolean)` | `true` | The opening and closing transition. Reduced motion skips it anyway. |
| `setNavigator(Navigator)` | none | Escape and the mouse back button go back in the navigator before closing the screen. |

Override `shouldCloseOnEsc()` to keep Escape from closing the screen, for example on a replacement title screen.

## Content placement

The content element fills the screen. Position a panel inside it with `anchor(Anchor.CENTER)` or another anchor, and size it with `width`, `widthPercent`, `maxWidth` and the height equivalents:

```java
panel(...).widthPercent(92).maxWidth(640).heightPercent(90).maxHeight(380).anchor(Anchor.CENTER);
```

This keeps a panel comfortable on large windows and still usable on small ones. Content that can be taller than the panel belongs in a `scroll(...)` view that grows.

## The background

On the title screen the panorama shows behind the interface; in a world, the world does. Frosted surfaces blur that scene. Minecraft's HUD draws under screens as usual.

## Input and vanilla widgets

Elements see input first. Anything they don't consume is passed to vanilla handling, so buttons that other mods add to every screen through Fabric's screen API keep working, and they draw above the interface. While a text field is focused, game key bindings are suspended, so typing `E` doesn't open the inventory.

## Reaching the root

`ui()` returns the screen's `UiRoot` while it is open, and `null` before the first open. Elements have `root()`, so code inside the tree rarely needs the screen. The root is where overlays live: `Toasts.show(ui(), Tone.SUCCESS, "Saved")`.

## Narration

The screen reports the focused element to Minecraft's narrator: its label, role, value and state, for example "Particles, switch, on". Give icon-only buttons a `label(...)`. See [Events and input](events.md#accessibility).

## Embedding elements in another screen

To add FilaMCUI elements to a screen you don't control, create a `UiRoot` and drive it: call `frame` during the screen's render-state extraction, forward the pointer, scroll, key and character events, and call `dispose()` when the screen closes. `UiScreen` is the reference implementation.

## See also

- [Navigation](navigation.md) for multi-page screens.
- [HUDs](hud.md) for in-game overlays.
- [Vanilla integration](vanilla-integration.md) for replacing vanilla screens.
