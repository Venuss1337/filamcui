# Absolute and stacked layout

## Stacks

`stack(...)` layers children in the same space; later children are drawn on top. The stack is as large as its largest child. `align(horizontal, vertical)` sets the default alignment of children and `center()` centres them; a child's `justifySelf` and `alignSelf` override it.

Any element with children but no layout of its own stacks them this way.

## Absolute positioning

Any element can leave its parent's flow. It then takes no space among its siblings and is positioned against the parent's border box.

**Anchors** put the element's anchor point on the same point of the parent: `TOP_LEFT`, `TOP`, `TOP_RIGHT`, `LEFT`, `CENTER`, `RIGHT`, `BOTTOM_LEFT`, `BOTTOM`, `BOTTOM_RIGHT`. A margin keeps the element away from the edges it is anchored to.

```java
stack(
    image(PREVIEW, 160, 90),
    badge("Live").tone(Tone.SUCCESS).anchor(Anchor.TOP_LEFT).margin(6),
    iconButton(Icons.MORE).variant(ButtonVariant.GHOST).anchor(Anchor.TOP_RIGHT).margin(4),
    caption("1920 × 1080").anchor(Anchor.BOTTOM_RIGHT).margin(6)
);
```

**Offsets** position an edge at a distance from the parent's matching edge: `left`, `top`, `right`, `bottom`. Setting both `left` and `right` (or `top` and `bottom`) stretches the element between them unless it has a fixed width (or height). `inset(u)` stretches it over the whole parent, `u` units in from every edge.

```java
stack(
    content,
    well().inset(8).opacity(0.5f),
    spinner().left(12).bottom(12)
);
```

Percentage sizes of an absolute element refer to its parent's box. A screen's content fills the screen, so `panel(...).anchor(Anchor.CENTER)` centres a panel on screen.

## Z-order

Siblings paint in order, later on top. `zIndex(n)` changes that among siblings: higher is on top, ties keep tree order. Hit testing follows paint order exactly, so the element you see on top receives the click.

## Overlays

Menus, popovers, selects, tooltips, dialogs and toasts are **overlays**: they live above the whole tree, outside any clipping, and are placed relative to an element or the screen. Components open them for you. To show your own content as an overlay:

```java
Overlay overlay = root.show(content, OverlayPlacement.below(anchorElement));
overlay.dismissOnOutsideClick();
```

| Placement | Position |
|---|---|
| `OverlayPlacement.centered()` | The middle of the screen. |
| `below(anchor)`, `above(anchor)` | Next to an element, flipping to the other side when there is no room. |
| `dropdown(anchor)` | Below an element and at least as wide as it. |
| `at(x, y)` | At a point, such as the pointer for a context menu. |
| `screen(anchor, margin)` | A corner or edge of the screen. |

`Overlay` options: `modal()` blocks input to everything beneath and keeps keyboard focus inside, `scrim()` dims everything beneath, `dismissOnOutsideClick()`, `dismissOnEscape(boolean)`, `pointerTransparent()` lets clicks pass through, and `onClose(Runnable)`. Overlays keep to the screen: anchored ones flip and shift to stay visible.
