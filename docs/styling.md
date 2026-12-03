# Styling

Components don't hard-code their appearance. Each visible part asks the theme for the style of a **slot**, such as `Slots.BUTTON_PRIMARY` or `Slots.PANEL`, and applies the layers of its current **interaction states**. You change appearance at three levels: the theme (every instance), the slot an element uses (a variant), or one instance.

## Styles

A `Style` is a set of optional properties. Unset properties fall through to the level below.

| Property | Builder method | Meaning |
|---|---|---|
| fill | `background(argb)`, `background(start, end, degrees)` | Solid or linear-gradient fill. |
| frost | `frost(0..1)` | How much blurred scene shows through. Only panels should use it; see [Materials](materials.md). |
| grain | `grain(0..1)` | Film grain, stable while animating. |
| light | `light(0..1)` | A key light from above: brighter upper rim, dimmer lower rim. |
| border | `border(width, argb)` | Drawn inside the edge. |
| shadow | `shadow(Material.Shadow)` | Soft shadow: blur, offset and colour. |
| radius | `radius(u)` | Corner radius; `Style.PILL` rounds the shorter side fully. |
| foreground | `foreground(argb)` | The content colour: text and icons inside inherit it. |
| font | `font(TextStyle)` | The font of text inside, unless the text sets its own role. |
| padding | `padding(...)` | Default padding of the element. |
| opacity, scale | `opacity(v)`, `scale(v)` | Visual only; layout is unaffected. |

A `StyleSet` is a base style plus one optional layer per state:

```java
StyleSet.builder()
    .background(0x1FFFFFFF).foreground(0xFFE4ECF5).radius(Style.PILL)
    .hovered(s -> s.background(0x2EFFFFFF).foreground(0xFFFFFFFF))
    .pressed(s -> s.scale(0.97f))
    .disabled(s -> s.opacity(0.45f))
    .build();
```

## States

States are applied in this order, so later ones win: `HOVERED`, `FOCUSED`, `PRESSED`, `SELECTED`, `CHECKED`, `ERROR`, `DISABLED`. A disabled element therefore looks disabled even while hovered, and a pressed one shows its press over its hover.

When the resolved style changes, every colour and number glides to its new value on the theme's quick spring. Font and padding change immediately because they affect layout. Under reduced motion everything changes immediately.

## Precedence

From lowest to highest:

1. **The slot's default style**, computed from the theme's tokens (colours, shape, surfaces, sizes).
2. **The theme's slot edits** (`Theme.Builder.style(slot, ...)`), in the order they were added.
3. **The slot the element uses**: a variant, such as `ButtonVariant.DANGER`, or `styleSlot(slot)`.
4. **Instance overrides** from `element.style(...)`, merged base onto base and layer onto layer.
5. **State layers**, applied in state order to the merged result.

Because overrides merge level by level, overriding a property in the base doesn't stop a state layer from changing the same property. To change how a property looks on hover, override the hover layer too, as in the example below.

## Variants

Variants choose another slot. Buttons have six:

```java
row(
    button("Save").variant(ButtonVariant.PRIMARY),
    button("Cancel"),
    button("Delete world").variant(ButtonVariant.DANGER)
).gap(6);
```

`styleSlot(slot)` makes any element use any slot, so a row can look like a card (`Slots.CARD`) or a navigation item (`Slots.NAV_ITEM`, which has hover and selected styles).

## One instance

```java
button("Reset everything").style(style -> style
    .border(1, 0xFFF5B23D)
    .foreground(0xFFF5B23D)
    .hovered(hover -> hover.background(0x33F5B23D)));
```

Components with several parts expose one edit method per part, such as `Toggle.thumbStyle`, `Slider.fillStyle` and `Slider.thumbStyle`, and `Checkbox.boxStyle`. `style(...)` edits the main part.

Prefer theme colours over literals: they read `effectiveTheme().colors()` and keep working in light themes. Instance overrides with literal colours are for one-off accents.

## Your own slots

A slot is a name and a function from theme to style, so a custom slot adapts to every theme:

```java
static final Slot QUEST_CARD = Slot.of("yourmod:quest_card", theme -> StyleSet.builder()
    .background(theme.colors().raised(), theme.colors().raisedEnd(), 90)
    .border(0.5f, theme.colors().border())
    .radius(theme.shape().large())
    .padding(10)
    .hovered(hover -> hover.border(0.5f, theme.colors().borderStrong()))
    .selected(selected -> selected.border(1, theme.colors().accent()))
    .build());

static Flex questCard(String title, String detail) {
    return column(heading(title), caption(detail)).gap(3).styleSlot(QUEST_CARD);
}
```

Themes can then edit it like a built-in slot with `Theme.Builder.style(QUEST_CARD, ...)`.

## Built-in slots

| Group | Slots |
|---|---|
| Surfaces | `PANEL`, `CARD`, `WELL`, `HUD`, `SEPARATOR`, `SCRIM`, `POPOVER`, `DIALOG`, `TOOLTIP`, `TOAST`, `CALLOUT` |
| Buttons | `BUTTON_PRIMARY`, `BUTTON_SECONDARY`, `BUTTON_TINTED`, `BUTTON_OUTLINED`, `BUTTON_GHOST`, `BUTTON_DANGER` |
| Controls | `SWITCH_TRACK`, `SWITCH_THUMB`, `CHECKBOX`, `RADIO`, `SLIDER_TRACK`, `SLIDER_FILL`, `SLIDER_THUMB`, `TEXT_FIELD`, `CHIP`, `KEYCAP` |
| Choice bars | `SEGMENTED_TRACK`, `SEGMENTED_INDICATOR`, `SEGMENT`, `TABS_TRACK`, `TABS_INDICATOR`, `TAB` |
| Lists and navigation | `LIST_ITEM`, `NAV_ITEM`, `NAV_INDICATOR`, `TABLE_HEADER`, `MENU_ITEM`, `SCROLLBAR` |
| Feedback | `PROGRESS_TRACK`, `PROGRESS_FILL`, `BADGE`, `SKELETON`, `AVATAR` |
| Minecraft | `ITEM_SLOT` |
