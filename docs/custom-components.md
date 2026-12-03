# Custom components

There are three ways to make a component, from least to most work:

1. **Compose** existing components in a method or class.
2. **Draw** your own element by extending `Element`: measure, paint, handle input.
3. **Lay out** children your own way by extending `Container` with a layout.

Custom components use exactly the same API as the built-in ones. The showcase's `Gauge`, `SpringTrack` and `PingBars` are complete examples.

## Composition

Most components are compositions. A method returning an element is enough:

```java
static Flex statCard(String name, String value, String change, boolean better) {
    return card(
        text(name.toUpperCase()).role(TextRole.LABEL).tertiary(),
        text(value).role(TextRole.HEADLINE),
        text(change).role(TextRole.CAPTION).tone(better ? Tone.SUCCESS : Tone.DANGER)
    ).gap(3);
}
```

When a composition needs its own methods or state, extend `Container` and add children in the constructor. `Flex` is final; use a `FlexLayout` inside your container, as in the toolbar example below.

## Drawing your own

Extend `Element<YourType>` (the type parameter makes fluent methods return your type) and override what you need:

| Override | Purpose |
|---|---|
| `measureContent(Constraints)` | The content's natural size. Return `constraints.clamp(width, height)`. Padding is added for you. |
| `paint(PaintContext)` | Drawing. Call `super.paint(context)` first to draw the style's box. |
| `defaultSlot()` | The theme slot that styles the element's box and content colour. |
| `defaultFocusable()` | `true` for interactive components. |
| `cursorKind()` | The cursor over the element. |
| `onPointerDown`, `onPointerDrag`, `onPointerUp` | Pointer input. Return `true` from `onPointerDown` to consume the press and capture the pointer. |
| `onScroll`, `onKey`, `onCharacter` | Wheel, keys and text. Return `true` to consume. |
| `onHoverChanged`, `onFocusChanged` | State changes. |
| `narrationRole()`, `narrationValue()`, `defaultLabel()` | What the narrator says. |
| `onFrame()` | Per-frame work, after `setWantsFrames(true)`. Call `super.onFrame()`. |
| `onAttach()`, `onDetach()` | Acquire and release anything outside the element. |

A rating control that uses its own slot, so every theme can style it:

```java
static final Slot RATING_STAR = Slot.of("yourmod:rating_star", theme -> StyleSet.builder()
    .foreground(theme.colors().textDisabled())
    .hovered(hover -> hover.foreground(theme.colors().textSecondary()))
    .checked(checked -> checked.foreground(theme.colors().warning()))
    .build());

/** Five stars: click or use the arrow keys to rate. */
static final class Rating extends Element<Rating> {
    private int stars;
    private int hoveredStar = -1;
    private IntConsumer listener = value -> {};

    Rating() {
        label("Rating");
        setWantsFrames(true); // onFrame tracks the hovered star.
    }

    Rating onChange(IntConsumer value) {
        listener = value;
        return this;
    }

    @Override
    protected Slot defaultSlot() {
        return RATING_STAR;
    }

    @Override
    protected boolean defaultFocusable() {
        return true;
    }

    @Override
    protected CursorKind cursorKind() {
        return CursorKind.POINTER;
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        float side = effectiveTheme().sizes().icon();
        return constraints.clamp(side * 5 + 8, side);
    }

    @Override
    protected boolean onPointerDown(PointerEvent event) {
        if (!event.isPrimary()) return false;
        set(starAt(event.x()) + 1);
        return true;
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        hoveredStar = isHovered() ? starAt(pointerX()) : -1;
    }

    @Override
    protected boolean onKey(KeyPress key) {
        if (key.isLeft() || key.isRight()) {
            set(Math.clamp(stars + (key.isRight() ? 1 : -1), 0, 5));
            return true;
        }
        return super.onKey(key);
    }

    @Override
    protected String narrationValue() {
        return stars + " of 5 stars";
    }

    private int starAt(float x) {
        return Math.clamp((int) (x / (width() / 5)), 0, 4);
    }

    private void set(int value) {
        stars = value;
        listener.accept(value);
    }

    @Override
    protected void paint(PaintContext context) {
        super.paint(context);
        float side = context.theme().sizes().icon();
        for (int i = 0; i < 5; i++) {
            int states = context.states() & ~InteractionState.HOVERED.bit();
            if (i < stars) states |= InteractionState.CHECKED.bit();
            if (i <= hoveredStar) states |= InteractionState.HOVERED.bit();
            // Each star resolves the slot's style for its own states, so themes can restyle the stars.
            int color = mainStyle().resolve(context.theme(), states).foregroundOr(context.contentColor());
            context.icon(Icons.STAR, context.x() + i * (side + 2), context.y(), side, color);
        }
    }
}
```

### The paint context

`PaintContext` gives the element's rectangle (`x`, `y`, `width`, `height`, `right`, `bottom`, `centerX`, `centerY`), its `theme()`, its interaction `states()` and inherited `contentColor()`, and drawing methods: `surface`, `rectangle`, `roundedRectangle`, `text`, `line`, `polyline`, `area`, `rectangles`, `image`, `item`, `icon`, plus `clip`, `transform` and `fade` scopes. `PaintContext.centeredBaseline(top, height, font)` centres text optically. `canvas()` exposes the full low-level [Canvas](custom-rendering.md).

Paint is called every frame. Keep it free of allocation where it's simple to do so: reuse arrays, prefer `CharSequence` builders for changing numbers, and resolve styles through `mainStyle()` or a `StylePart`, which cache.

### Several styled parts

A component with several visible parts keeps a `StylePart` per part, each with its own slot, and offers an edit method for each, as `Toggle.thumbStyle` does:

```java
private final StylePart needle = new StylePart(MY_NEEDLE_SLOT);

protected void paint(PaintContext context) {
    needle.update(context, context.states());
    needle.paintBox(context, needleRect);
}
```

A `StylePart` animates between state styles on the theme's quick spring.

### Values

For a control with a value, extend `ValueControl<T, S>` instead of `Element`. It provides `value`, `bind`, `onChange` and the once-per-frame reading of bound values; implement `valueShown(value, first)` to update when the shown value changes and call `commit(value)` when the player changes it.

### Animation

Use `AnimatedFloat` and `AnimatedColor` for values that follow state, with the theme's motion tokens (`context.theme().motion().glide()`), and `play` for authored animations. See [Animation](animation.md).

## Your own layout

Extend `Container` and delegate to a layout from `dev.wiktorfila.filamcui.layout`, or implement your own measuring and arranging:

```java
static final class Toolbar extends Container<Toolbar> {
    private final FlexLayout layout = new FlexLayout(Axis.HORIZONTAL);

    Toolbar(Element<?>... items) {
        layout.setGap(4);
        add(items);
        styleSlot(Slots.WELL);
        padding(3);
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return layout.measure(children(), constraints);
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        layout.arrange(children(), x, y, width, height);
    }
}
```

`measureContent` may be called several times per layout with different constraints and must not move anything. `arrangeContent` places each child with `child.place(x, y, width, height)` inside the content box it receives, after measuring the child with constraints the size satisfies. Absolutely positioned children are placed for you. The layout algorithms take any `LayoutNode`, so they are unit-testable without Minecraft; see `src/test/java/dev/wiktorfila/filamcui/layout`.

## Guidelines

- Read colours, sizes, radii, fonts and motion from the theme rather than hard-coding them.
- Make interactive components work with the keyboard and give them a narration role and value.
- Respect reduced motion: `AnimatedFloat`, `StylePart` and `play` do it for you; for continuous motion, check `context.root().reducedMotion()`.
- Don't keep references to elements across screens; build new ones.
