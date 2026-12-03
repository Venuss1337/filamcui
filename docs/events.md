# Events and input

## Pointer

| Method | Called when |
|---|---|
| `onClick(Runnable)` | The primary button is released over the element after being pressed on it. Enter and Space on a focused element do the same. |
| `onRightClick(Consumer<PointerEvent>)` | The secondary button is released over it. |
| `tooltip(title)`, `tooltip(title, detail)` | The pointer rests on it. |
| `cursor(CursorKind)` | The pointer is over it: `POINTER`, `TEXT`, `RESIZE_HORIZONTAL`, `RESIZE_VERTICAL`, `NOT_ALLOWED`. Interactive components set this themselves. |

A `PointerEvent` carries the position relative to the element (`x`, `y`), on screen (`screenX`, `screenY`), the button, modifiers and click count.

**Hit testing** uses what was painted: the topmost visible element under the pointer receives the event, respecting clipping, transforms, z-order and overlays. A modal overlay blocks everything beneath it.

**Bubbling.** Events go to the hit element first and then to its ancestors until one consumes them. The element that consumes a press **captures** the pointer: it receives the drag and the release even outside its bounds. A disabled element consumes pointer input without reacting, so clicks never fall through it. `pointerTransparent(true)` makes an element invisible to the pointer, so events go to what is beneath.

The wheel goes to the element under the pointer and bubbles the same way; scroll views pass it on when they can't scroll further.

## Keyboard

Keys go to the focused element and bubble up through its ancestors. `onKeyPress` handles keys on any element; return `true` to consume:

```java
column(...).onKeyPress(key -> {
    if (key.hasControl() && key.key() == KeyPress.KEY_DELETE) {
        notes.clear();
        return true;
    }
    return false;
});
```

`KeyPress` has helpers (`isEnter`, `isEscape`, `isUp`, `hasShift`, `hasControl`, ...) and a `shortcut()` that maps the platform's select all, copy, cut, paste, undo and redo. Key codes are Minecraft 26.3's SDL scancodes; use the constants on `KeyPress` or `InputConstants`.

What happens to keys nobody consumes:

| Key | Effect |
|---|---|
| Tab, Shift+Tab | Moves focus to the next or previous focusable element. |
| Escape | Closes the topmost overlay, then goes back in the screen's navigator, then closes the screen. |
| Anything else | Returned to Minecraft, so vanilla behaviour applies. |

## Text input

Characters go to the focused element that accepts text, such as a text field. They come from Minecraft's text input events, so keyboard layouts behave as in vanilla text fields. While a text field is focused, game key bindings are suspended so typing doesn't move the player or open menus.

## Focus

- Interactive components are focusable by default. `focusable(boolean)` changes that for any element.
- `requestFocus()` focuses an element in code. The root's `focus(element, byKeyboard)` and `clearFocus()` give full control.
- The focus ring shows only after keyboard input, so clicking with the mouse doesn't leave rings behind.
- Tab order is tree order: depth first, in the order children were added, which matches reading order for rows and columns. Hidden and disabled elements are skipped.
- A modal dialog keeps focus inside itself and returns it to the previous element when it closes.
- Focusing an element inside a scroll view scrolls it into view.

## Disabled elements

`disabled(true)`, `enabled(false)` or `disabled(observable)` disables an element and everything inside it: no hover, no focus, no input, and the theme's disabled style.

## Accessibility

FilaMCUI reports the focused element to Minecraft's narrator, which reads it aloud when narration is enabled.

The narration combines a **label**, a **role** and a **value or state**, for example "Particles, switch, on" or "Volume, slider, 80 percent". Components provide role and value. The label comes from the visible text, or from `label(...)`:

```java
iconButton(Icons.CLOSE).label("Close settings").tooltip("Close", "Esc").onClick(close);
```

Give every icon-only button a label. Custom components provide their own role and value by overriding `narrationRole()` and `narrationValue()`; see [Custom components](custom-components.md).

Other accessibility support:

- Every interactive component is usable with the keyboard alone.
- Reduced motion (`MotionPreferences`) replaces movement with immediate changes or gentle fades.
- Theme colours keep text contrast at 4.5:1 or more in the built-in themes; status is always carried by text or shape, never colour alone.
- `Typography.inter(scale)` and `Sizes.COMFORTABLE` make text and targets larger.

## Sounds

Themes with `interactionSounds(true)`, such as Craft, play Minecraft's click sound when controls are activated.
