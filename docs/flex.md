# Flex: rows and columns

`row(...)` and `column(...)` lay children out along one axis, the **main axis**, as CSS flexbox does. `panel`, `card` and `well` are columns with a theme style.

```java
static Flex settingsRow(String title, String description, Element<?> control) {
    return row(
        column(text(title).role(TextRole.BODY_STRONG), caption(description)).gap(2).grow(1),
        control
    ).gap(12);
}
```

## Container settings

| Setting | Default | Meaning |
|---|---|---|
| `gap(u)` | 0 | Space between neighbouring children. |
| `justify(Justify)` | `START` | Where leftover main-axis space goes: `START`, `CENTER`, `END`, `SPACE_BETWEEN`, `SPACE_AROUND`, `SPACE_EVENLY`. Only applies when no child grows. |
| `align(Align)` | rows `CENTER`, columns `STRETCH` | How children sit across the axis: `START`, `CENTER`, `END`, `STRETCH`, `BASELINE` (rows). |
| `wrap(boolean)` | `false` | Start a new line when the next child doesn't fit. |
| `lineGap(u)` | 0 | Space between wrapped lines. |
| `alignLines(Justify)` | `START` | How wrapped lines share extra cross-axis space. |

Rows centre their children vertically because labels, icons and controls usually share a centre line. Columns stretch children to their width, so text wraps at the column's width and rows inside a column span it.

A container without a fixed size hugs its content, like CSS `inline-flex`. Give it `fillWidth()`, `grow(1)` in its parent, or a width to make it larger.

## Child settings

| Setting | Default | Meaning |
|---|---|---|
| `grow(f)` | 0 | Share of leftover space this child takes. |
| `shrink(f)` | 1 (controls 0) | How readily the child gives up space when there is too little, in proportion to `shrink × size`. 0 never shrinks. |
| `basis(u)` | measured size | The size along the axis before growing or shrinking. |
| `alignSelf(Align)` | container's `align` | Overrides the cross-axis alignment for this child. |
| `margin(...)` | 0 | Extra space around this child. |

Buttons, toggles, checkboxes and other controls default to `shrink(0)`: a squeezed control is never useful.

## Common patterns

**Push items apart** with a growing spacer:

```java
row(
    iconButton(Icons.ARROW_LEFT).variant(ButtonVariant.GHOST),
    title("Worlds"),
    spacer(),
    searchField().placeholder("Search").width(140),
    button("Create").variant(ButtonVariant.PRIMARY).leadingIcon(Icons.PLUS)
).gap(8).align(Align.CENTER);
```

**Distribute** with `justify` when nothing grows:

```java
row(button("Back"), button("Next").variant(ButtonVariant.PRIMARY))
    .justify(Justify.SPACE_BETWEEN);
```

**Wrap** chips or tags:

```java
Flex row = row().wrap(true).gap(4).lineGap(4);
for (String name : names) row.add(chip(name));
```

**Header and scrolling body**:

```java
column(
    title("Mods"),
    separator(),
    scroll(content).grow(1)
).gap(8).fillHeight();
```

**Equal columns**: give each child `grow(1)` and `basis(0)`, so they share the whole width regardless of content.

**Baseline alignment**: `row(...).align(Align.BASELINE)` lines up text of different sizes, such as a large number and its unit.

## The algorithm

1. **Base sizes.** Each child's base size is its `basis`, or its measured size. Children are measured with the container's cross size as the limit, and exactly at it when they stretch, so wrapping text measures at its final width.
2. **Lines.** Without wrapping, all children share one line. With wrapping, a line breaks before the first child that doesn't fit.
3. **Flexible lengths.** Positive leftover space goes to children with `grow`, in proportion. When the line is too long, space is taken from children with `shrink`, in proportion to `shrink × base size`. A child that hits its minimum or maximum is frozen there and the rest is redistributed, as in CSS.
4. **Cross sizes.** Children are measured again at their final main size. A line is as tall as its tallest child; a single line in a container of fixed height is that height. Stretching children fill it.
5. **Placement.** `justify` distributes leftover space along the line, `align` places children across it, and `alignLines` distributes lines.

### Differences from CSS

- **Growing children shrink first.** When a line is too long and some children grow, those children give up space first; the others shrink only once the growing ones reach their minimums. A growing child is the flexible region of its line, so `column(header, scroll(content).grow(1))` keeps the header at its height without extra settings. In CSS every child would shrink a little.
- **Almost no automatic minimum size.** A child's minimum is its `minWidth` or `minHeight`, or zero, so text in a row wraps rather than forcing the row wider (CSS needs `min-width: 0` for this). The exception is text in a column, which keeps the height of its lines.
- No reversed directions and no `auto` margins. Use `justify`, spacers and `alignSelf`.
