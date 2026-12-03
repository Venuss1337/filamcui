# Troubleshooting

## Layout

**An element is too small or zero-sized.** Containers hug their content. A `row` without `grow(1)` or a width is only as wide as its children. A `scroll(...)` view needs a height or `grow(1)` in a column to have something to scroll within.

**Text overlaps or is cut off.** Text wraps at the width it gets; in a row, give the text `grow(1)` so it gets the remaining width, and keep controls beside it at `shrink(0)` (the default for controls). If a column is too short for its text, the text keeps its height and the column overflows: put the content in a `scroll(...)` or give the screen's panel more height.

**A panel touches the screen edge.** Use `margin(...)` with `anchor(...)`; the margin keeps an anchored element away from the edges it is anchored to. Use `widthPercent` with `maxWidth` so panels fit small windows.

**`widthPercent` or `heightPercent` has no effect.** Percentages refer to the space the parent offers. Inside a scroll view's scrolling direction, or a container that hugs its content, there is no limit, and a percentage behaves like automatic.

**`justify` does nothing.** It distributes leftover space, and there is none when a child grows. Remove the `grow`, or use spacers.

## Input

**Clicks don't reach an element.** Something on top receives them: an overlay, an absolutely positioned element, or a sibling with a higher `zIndex`. Make decorative layers `pointerTransparent(true)`. Disabled elements consume clicks without reacting.

**Typing moves the player.** Only a focused text field suspends key bindings. Elements that handle characters themselves must return `true` from `acceptsTextInput()`.

**Escape closes the screen instead of going back.** Register the navigator with `setNavigator(navigator)`.

## Rendering

**Item icons crash on the title screen** with "Components not bound yet". Item stacks can't be created before a world loads in 26.3. Guard with `ItemView.itemsAvailable()`.

**Items or player heads don't fade.** Minecraft draws them; they don't support partial opacity, so they hide below half opacity during fades.

**A frosted surface shows the world instead of the panel beneath it.** Frost samples the scene behind the whole interface, not other interface elements. Use translucent fills for surfaces on top of panels.

**Characters show in Minecraft's font.** The bundled Inter subset covers Latin, Latin Extended-A and Greek. Other scripts fall back to Minecraft's font. Use your own font for full coverage; see [Typography](typography.md).

**Text is blurry.** Text is rasterised at its real size. A `scale` transform enlarges the rasterised glyphs; use a larger font size instead.

## Threading

**Exceptions, missed updates or flicker after background work.** Elements or `State` objects were changed off the client thread. Return data from the background task and apply it with `Ui.async` or `Minecraft.getInstance().execute(...)`.

## State

**A control doesn't update when my value changes.** Controls bound with `bind(getter, setter)` read the getter every frame; check that it returns the new value. Controls given `value(v)` own their value and don't follow yours: use `bind`.

**`IllegalStateException: A State listener tried to change the same State during notification`.** A listener set the state it was listening to. Derive the value with `map` instead, or set it from somewhere else.
