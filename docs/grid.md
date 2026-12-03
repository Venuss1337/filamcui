# Grid

`grid(...)` places children in columns and rows. It covers the parts of CSS grid that interfaces use: explicit and responsive columns, fixed, automatic and flexible tracks, gaps, spans and automatic placement.

```java
grid(
    text("Name"), textField(),
    text("Seed"), textField().placeholder("Random"),
    text("Notes"), textField().placeholder("Optional")
).columns(Track.auto(), Track.flex(1)).gap(6, 10).alignItems(Align.CENTER);
```

## Tracks

| Track | Size |
|---|---|
| `Track.fixed(u)` | Exactly `u` units. |
| `Track.auto()` | The largest item that sits only in this track. |
| `Track.flex(share)` | A share of the space left after fixed and automatic tracks, like CSS `fr`. |
| `Track.flex(share, minimum)` | The same, never below `minimum`, like `minmax(min, 1fr)`. |

`columns(Track...)` sets the columns, `columns(n)` makes `n` equal flexible ones. `rows(Track...)` sets the first rows; later rows use `implicitRows(Track)`, automatic by default. A grid with flexible columns fills the width it is offered. Where the grid's size is not limited, flexible tracks size like automatic ones.

## Gaps and alignment

- `gap(u)` sets both gaps; `gap(rowGap, columnGap)` sets them separately.
- `justifyItems(Align)` and `alignItems(Align)` place items inside their cells horizontally and vertically. The default, `STRETCH`, fills the cell.
- An item's own `justifySelf` and `alignSelf` override them.

## Placement and spans

Items fill cells in reading order, skipping occupied cells. `cell(column, row)` places an item explicitly (zero-based), and `span(columns, rows)` makes it cover several cells:

```java
grid(
    card(heading("Frame time"), lineChart(Series.of(4, 6, 5, 7))).span(2, 1),
    card(heading("Memory"), progress(0.42f)),
    card(heading("Entities"), text("1 204").role(TextRole.HEADLINE)),
    card(heading("Chunks"), text("625").role(TextRole.HEADLINE)),
    card(heading("Ticks"), text("20.0").role(TextRole.HEADLINE))
).columns(Track.flex(1), Track.flex(1), Track.flex(1)).gap(8);
```

Explicitly placed items go first; the rest fill the remaining cells. Spans wider than the grid are reduced to its column count.

## Responsive columns

`responsiveColumns(minimumWidth)` fits as many equal columns of at least that width as the grid's width allows, like CSS `repeat(auto-fill, minmax(min, 1fr))`. Cards reflow when the window or GUI scale changes:

```java
Grid grid = grid().responsiveColumns(140).gap(8);
grid.addAll(cards);
```

## Sizing in detail

1. Fixed columns take their size. Automatic columns take their widest single-column item. Items spanning several columns enlarge the automatic columns they cover if they don't fit.
2. Flexible columns share the remaining width by share, never below their minimum.
3. Items are measured at the width of their cells, then rows are sized from item heights the same way.
4. Each item is aligned in its cell.
