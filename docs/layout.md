# Layout

FilaMCUI lays out with **box constraints**. A parent offers each child a range of sizes (a minimum and maximum width and height), the child chooses a size inside that range, and the parent positions it. The rules of each container are on their own pages:

| Container | Created with | Page |
|---|---|---|
| Row, column | `row(...)`, `column(...)`, `panel(...)`, `card(...)`, `well(...)` | [Flex](flex.md) |
| Grid | `grid(...)` | [Grid](grid.md) |
| Stack | `stack(...)` | [Absolute and stacked](absolute.md) |
| Scroll view | `scroll(content)` | below |

Any element can also leave its parent's flow and be positioned [absolutely](absolute.md).

Layout runs only when something changed. A frame without changes paints the previous result.

## The box

Each element has, from the outside in:

- a **margin**: space kept free around it, outside its edge. Margins are never collapsed.
- a **border box**: its size, which is what `width` and `height` set and what styles paint.
- **padding**: space inside the edge, around the content. A style can supply padding, for example a button's; setting `padding(...)` on the element replaces it.

```java
text("Inset").padding(4, 8).margin(6);   // vertical, horizontal; then all four sides
```

Padding and margin take one value (all sides), two (vertical, horizontal) or four (top, right, bottom, left, the CSS order).

## Sizing

Without settings an element is as large as its content needs, within what its parent allows. These settings narrow that:

```java
column(
    text("Fixed").width(120),
    text("Half of the parent").widthPercent(50),
    text("Between 80 and 200").minWidth(80).maxWidth(200),
    image(PREVIEW, 16, 9).fillWidth().aspectRatio(16f / 9f)
).gap(6);
```

| Setting | Meaning |
|---|---|
| `width(u)`, `height(u)`, `size(w, h)` | A fixed size in GUI units. |
| `widthPercent(p)`, `heightPercent(p)` | A percentage of the space the parent offers. Where the parent doesn't limit that axis, such as the height inside a vertical scroll view, it behaves like automatic. |
| `fillWidth()`, `fillHeight()` | 100%. In a row prefer `grow(1)`, which shares space with siblings. |
| `minWidth`, `maxWidth`, `minHeight`, `maxHeight` | Limits. When an element's own minimum and maximum conflict, the minimum wins. |
| `aspectRatio(r)` | Width divided by height. The free dimension follows the other; if both are free, height follows width. |

The parent's constraints always win: an element never reports a size outside the range it is offered. A child that is too large for its parent is limited, not allowed to overflow, unless the parent's own rules let it (a column whose content keeps its height, for example).

## Visibility

| Setting | Space | Painted | Input |
|---|---|---|---|
| `visible(true)` (default) | yes | yes | yes |
| `invisible(true)` | kept | no | no |
| `visible(false)` | removed | no | no |

`visible(observable)` follows an `Observable<Boolean>`. `Ui.when(condition, builder)` builds content the first time the condition holds and fades it in and out.

## Visual transforms

`opacity`, `scale`, `translate` and `zIndex` change how an element is drawn without changing layout, so animating them never moves siblings. Scale is about the element's centre. Hit testing follows the transformed position, so a scaled button is clickable where it appears.

## Scrolling

`scroll(content)` shows part of a larger element. The view itself is as large as its content until its parent limits it, so give it a height, or `grow(1)` in a column, to make it scroll:

```java
column(
    title("Mods"),
    separator(),
    scroll(content).grow(1)
).gap(8).fillHeight();
```

The content is laid out at the view's width with unlimited height (or the opposite, with `horizontal()`). When the content is shorter than the view, it is stretched to the view's height, so a growing child inside still fills the space.

- The wheel scrolls with momentum. The bar appears while scrolling or hovering; drag it, or click its track to page.
- Page Up, Page Down, Home and End scroll while something inside has focus. Moving focus with Tab scrolls the focused element into view.
- A view that can't scroll further in the wheel's direction passes the wheel to an outer one.
- `scrollTo(offset, animate)`, `scrollToStart()` and `scrollToEnd()` scroll in code. `position(ScrollPosition)` keeps the position in an object you own, so it survives rebuilding.

For long lists, use `list(...)`, `table(...)` or `tree(...)`: they are virtualized and only create the rows that are visible. See [Components](components.md#data).

## Text in layout

Text wraps to the width it is given and reports the height of its lines. In a row, text can shrink and wrap; give a label `grow(1)` to take the rest of the row. In a column, text never gets less height than its lines need. `singleLine()` truncates with an ellipsis instead of wrapping; `maxLines(n)` wraps up to `n` lines.

## Pixel snapping

Edges are snapped to device pixels when painting, so hairlines stay one pixel wide and adjacent boxes don't overlap or leave gaps at any GUI scale. Layout itself uses fractional units.
