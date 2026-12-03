# Core concepts

## Elements

An interface is a tree of **elements**. Every component, from `Text` to `Table`, extends `Element`, and so does anything you write yourself. Elements are ordinary Java objects that you create once and keep: the tree is *retained*, not rebuilt every frame.

```java
panel(
    title("Worlds"),
    list(worlds, world -> text(world.name())).grow(1),
    row(spacer(), button("Play").variant(ButtonVariant.PRIMARY))
).gap(8).width(280).anchor(Anchor.CENTER);
```

Settings are fluent and return the element's own type, so `button("Play").variant(...)` still has the button's methods after the shared ones. The `Ui` class has a short factory method for every built-in component. Every component also has a public constructor.

An element has at most one parent. Containers (`row`, `column`, `grid`, `stack`, `panel` and others) take children with `add`, `insert`, `remove`, `clear` and `setChildren`. Changes take effect on the next frame.

## The root and the frame

A `UiRoot` hosts one tree. `UiScreen` and `UiHud` create and drive one for you. Each frame, the root:

1. **Advances the clock.** All motion uses elapsed time, so animations look the same at 30 and 300 frames per second. Long pauses, such as an unfocused window, are skipped instead of replayed.
2. **Runs updates.** Elements that watch values (`watch`, `bind`, live `text(() -> ...)`) compare them with the last frame, and playing animations advance.
3. **Lays out**, only if something changed: a size, a text, a child, the window or the GUI scale. A frame where nothing changed skips layout entirely.
4. **Updates hover** against what was painted last frame, which is what the player saw.
5. **Paints** the tree, then overlays such as menus, dialogs, toasts and tooltips. Painting records each element's screen rectangle and clip. That record answers hit tests until the next frame.

Painting happens every frame because Minecraft redraws its GUI every frame. Painting is cheap: it converts the tree into Minecraft GUI render states, which Minecraft batches and draws.

## Units

Coordinates and sizes are **GUI units**: the scaled coordinates Minecraft gives screens, the same as `Screen.width` and `height`. At GUI scale 2, one unit is two pixels. Text is rasterised at the real pixel size, so it stays sharp at every GUI scale. Edges of boxes snap to device pixels.

Colours are sRGB ARGB integers such as `0xFFF3F6FA`. The theme's colour roles cover almost everything, so literal colours are rare in application code.

## Layout in one paragraph

Layout is box constraints, as in Flutter and CSS flexbox: a parent tells each child the smallest and largest size it may have, the child picks its size within that range, and the parent positions it. Rows and columns implement flexbox, grids implement CSS-style tracks, stacks layer children, and any child can be positioned absolutely against its parent. See [Layout](layout.md).

## Themes and styles

Every element has a **theme**, inherited from its parent and ultimately from the root. A theme is a set of tokens (colours, typography, spacing, shapes, sizes, surfaces, motion) plus a style for each **slot**, such as `BUTTON_PRIMARY` or `PANEL`. Components ask for slots and states; themes answer. There is no global mutable theme: you pass a theme to a screen or set one on part of a tree. See [Styling](styling.md) and [Themes](themes.md).

## State

Elements show values in three ways:

- **Constants.** `text("Hello")`.
- **Getters**, read once per frame: `text(() -> player.getName())`, `toggle().bind(config::enabled, config::setEnabled)`. Nothing has to notify the interface. This is the right choice for values owned by Minecraft or by your own classes.
- **Observables**: `State`, `ListState` and values derived from them with `map` and `combine`. Use them for interface state and for lists that change.

See [State](state.md).

## Ownership and cleanup

- Elements start working when they are **attached** to a live root and stop when **detached**. Subscriptions an element opened through `subscribe` close on detach and reopen on attach. Watches only run while attached. Animations started with `play` stop on detach.
- A `UiScreen` builds its tree once. Opening another screen on top detaches the tree; coming back attaches it again with its state intact. Closing the screen disposes its root.
- Elements read observables and getters by polling once per frame, so they register no listeners on your objects; an interface that is gone leaves nothing behind in your state.
- GPU resources (the frosted backdrop, glyph pages) are owned by FilaMCUI on the render thread and released on their own. See [Resources](resources.md).

## Threading

Create, change and read elements and `State` objects only on the client thread, which is also the render thread. Minecraft's input, tick and screen callbacks all run there.

For work on other threads, return data and let the interface pick it up: `Ui.async(future, builder)` shows a spinner until a `CompletableFuture` completes and then builds the content on the client thread. Anything else can hand results over with `Minecraft.getInstance().execute(...)`.

## Input in one paragraph

Pointer events go to the topmost element under the pointer and bubble up through its ancestors until one consumes them. The element that consumes a press captures the pointer until release. Keys go to the focused element and bubble the same way. Unconsumed Tab moves focus, unconsumed Escape closes the top overlay and then the screen. See [Events and input](events.md).

## Reduced motion

`MotionPreferences.setReducedMotion(true)` makes every spring settle immediately and every tween jump to its end, framework-wide. Components that move continuously, such as spinners and skeletons, switch to a still or pulsing form. A root can override the global setting with `setReducedMotion`. It is the only global switch in the framework.
