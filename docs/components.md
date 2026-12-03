# Components

Every component is created by a static method of `Ui` (import it statically) or by its constructor. All components are elements, so the shared settings from [Layout](layout.md), [Styling](styling.md) and [Events](events.md) apply to each of them: sizes, margins, `grow`, `disabled`, `tooltip`, `label`, `style`, `theme`, `onClick` and the rest.

**Controls with a value** (switches, sliders, fields, selects, tabs, lists) share one model, from `ValueControl`:

| Method | Meaning |
|---|---|
| `value(v)` | Sets the value. The control owns it. |
| `onChange(listener)` | Called when the player changes the value. Not called for `value(v)` or bound changes. |
| `bind(State<T>)` | The state owns the value. The control shows it and writes changes to it. |
| `bind(getter, setter)` | Your object owns the value. The getter is read once per frame; the setter receives changes. |
| `value()` | The current value. |

The narrator reads a control's label, role, value and state. Controls take keyboard focus with Tab and show a focus ring only after keyboard use.

Screenshots of every component in each theme are produced by `./gradlew runShowcaseTest`; the showcase (F8 in the development client) lets you try them.

## Layout

| Component | Created with | Purpose |
|---|---|---|
| `Flex` | `row(...)`, `column(...)` | A row or column. See [Flex](flex.md). |
| `Flex` with a slot | `panel(...)`, `card(...)`, `well(...)` | Columns styled as a top-level panel (glass in the default theme), a raised card, or a sunken well. |
| `Grid` | `grid(...)` | Columns and rows. See [Grid](grid.md). |
| `Stack` | `stack(...)` | Children layered in the same space. See [Absolute and stacked](absolute.md). |
| `Spacer` | `spacer()`, `spacer(u)` | Without an argument it grows, pushing neighbours apart; with one it is a fixed gap. |
| `Separator` | `separator()`, `verticalSeparator()` | A hairline across a column or down a row. |
| `ScrollView` | `scroll(content)` | Scrolls content larger than itself. See [Layout](layout.md#scrolling). |

## Text and media

### Text

`text(String)`, `text(() -> value)` (read every frame) or `text(observable)`. Shortcuts with a role: `title`, `heading`, `label` (small caps-style labels), `caption`.

| Method | Effect |
|---|---|
| `role(TextRole)` | `DISPLAY`, `HEADLINE`, `TITLE`, `HEADING`, `BODY`, `BODY_STRONG`, `VALUE` (tabular figures), `CAPTION`, `CAPTION_STRONG`, `LABEL`. |
| `primary()`, `secondary()`, `tertiary()`, `disabledColor()`, `tone(Tone)`, `color(argb)` | Colour. By default text takes the colour of the component it is in, so a label inside a button follows the button's hover colour. |
| `singleLine()`, `maxLines(n)` | Truncate with an ellipsis instead of wrapping indefinitely. |
| `align(Canvas.Align)`, `center()` | Horizontal alignment of lines. |
| `lineHeight(multiplier)`, `font(TextStyle)` | Overrides for the theme's typography. |

See [Typography](typography.md).

### Others

| Component | Created with | Notes |
|---|---|---|
| `IconView` | `icon(Icon)` | Theme icon size and the inherited content colour. `iconSize`, `color`, `tone`, `secondary`, `tertiary`. `Icons` has 55 vector icons drawn on a 16-unit grid; `Icon.texture(id)` and `Icon.fullColorTexture(id)` use textures. |
| `Image` | `image(texture, width, height)` | A texture from Minecraft's texture manager. `tint(argb)`, `aspectRatio`. |
| `Badge` | `badge(text)`, `badge(() -> text)` | A small status label tinted by `tone(Tone)`. |
| `Avatar` | `avatar(name)` | Initials on a tinted circle, for teams or entities without a skin. `diameter(u)`. |
| `KeyCap` | `keycap("F3")`, `keycap(keyMapping)` | A key drawn as a key cap. The key-mapping form follows rebinding. |

## Controls

### Button

`button(text)`, `iconButton(icon)`.

| Method | Effect |
|---|---|
| `variant(ButtonVariant)` | `PRIMARY` (accent fill, one per view), `SECONDARY` (default), `TINTED`, `OUTLINED`, `GHOST` (no chrome, for toolbars), `DANGER`. |
| `size(ControlSize)` | `SMALL`, `MEDIUM` (default), `LARGE`. Heights come from the theme. |
| `leadingIcon(icon)`, `trailingIcon(icon)` | Icons beside the label. |
| `onClick(Runnable)` | The action. Enter and Space activate a focused button. |
| `checked(boolean)`, `toggles(State<Boolean>)` | A toggle button: shows the checked state, and with `toggles` flips the state on click. |

Hover brightens, press dims and shrinks slightly, focus draws the accent ring, disabled fades.

### Switches and choices

| Component | Created with | Value | Notes |
|---|---|---|---|
| `Toggle` | `toggle()` | `Boolean` | A switch. Space or Enter flips it. |
| `Checkbox` | `checkbox(label)` | `Boolean` | Clicking the label toggles it. `indeterminate(true)` shows a dash. |
| `RadioGroup` | `radioGroup(options, labels)` | `T` | One tab stop; arrow keys move the selection. `horizontal()`. |
| `SegmentedControl` | `segmented(options, labels)` | `T` | Equal segments with a gliding lens, for two to five modes. Left and Right change it. |
| `Chip` | `chip(label)` | `Boolean` | A compact on/off filter with a status dot. Use a row of chips for multi-select filters. |
| `Select` | `select(options, labels)` | `T` | A dropdown list. Click, Enter, Space or Down opens it; Up and Down change the value while closed. `placeholder`. |

`labels` is a function from option to display text, so options can be any type, such as an enum.

### Ranges

| Component | Created with | Value | Notes |
|---|---|---|---|
| `Slider` | `slider(min, max)` | `Float` | Click the track to jump, drag to adjust. Arrows step, Page Up and Down move a tenth, Home and End go to the ends. `step(size)`, `format(f)` for the value readout, `range(min, max)`. |
| `RangeSlider` | `rangeSlider(min, max)` | `Range(low, high)` | Two thumbs that never cross. Left and Right move the low thumb, Up and Down the high one. |
| `NumberField` | `numberField(min, max)` | `Double` | Typed or stepped with buttons, arrows or the wheel. `step`, `decimals`. Invalid text shows the error state and keeps the last valid value. |
| `ColorPicker` | `colorPicker()` | `Integer` (ARGB) | Saturation and brightness square, hue strip and hex field. `withAlpha()` adds opacity. |

### Text input

| Component | Created with | Value | Notes |
|---|---|---|---|
| `TextField` | `textField()`, `searchField()` | `String` | Single-line editing with selection, word movement, clipboard, undo and redo. `placeholder`, `leadingIcon`, `clearButton(true)`, `password(true)`, `maxLength`, `filter(codepoint -> allowed)`, `onSubmit` (Enter), `validate(text -> error or null)`. |
| `ComboBox` | `comboBox(suggestions)` | `String` | A text field with matching suggestions below. Up and Down highlight, Enter accepts, Escape closes the list. |
| `KeybindField` | `keybind(keyMapping)` | `InputConstants.Key` | Click or press Enter, then press a key. Escape cancels; Backspace or Delete unbinds. |
| `FormField` | `field(label, control)` | | A label above a control and a help line below that turns into the error message. `help(text)`, `error(() -> message)`. A text field's validation error shows automatically. |

Text editing works on grapheme clusters, so a caret never splits an emoji or a combining sequence. While a text field is focused, game key bindings are suspended.

## Navigation

| Component | Created with | Notes |
|---|---|---|
| `Tabs` | `tabs(options, labels)` | A tab bar with a gliding lens. Value `T`. |
| `TabView` | `tabView(tabs, titles, pages)` | Tabs above their pages, sliding in the direction of the chosen tab. Pages are built on first view and kept. |
| `Sidebar` | `sidebar()`, `new Sidebar<T>()` | Vertical navigation: `section(label)`, `item(value, icon, label)`, `item(..., () -> badge)`. Up and Down move while focused. |
| `PageSwitcher` | `new PageSwitcher<>(order, selected, builder)` | Shows one page per value of any observable selection, sliding between them. |
| `Navigator` | `navigator(title, firstPage)` | A stack of pages: `push`, `back`, `backTo`, `replace`, `reset`. Pages beneath keep their state. |
| `Breadcrumbs` | `breadcrumbs(navigator)` | The path to the current page; earlier pages are links back. |
| `Pagination` | `pagination(pages)` | Numbered pages with gaps and previous/next buttons. Value is the zero-based page. |
| `Disclosure` | `disclosure(title, content)` | An expandable section. Value `Boolean` (open). The content's height animates. |

See [Navigation](navigation.md).

## Data

| Component | Created with | Notes |
|---|---|---|
| `ListView` | `list(items, rows)` | A virtualized list: only visible rows exist, so thousands of items cost one screenful. `rowHeight` (rows share one height), `key(item -> id)` keeps row elements across updates, `selectable()` makes the value the selected item, `onActivate` (Enter or double-click), `emptyState(element)`, `reveal(item)`, `items(list)`. Also accepts an observable list. |
| `Table` | `table(items)` | Columns over a virtualized list. `column(Table.Column.text(title, item -> text))` or `Column.element(title, item -> element)`, with `width(Track)`, `width(u)`, `alignRight()` and `sortBy(comparator)` (click the header to sort ascending, again descending, a third time for the original order). `selectable()`, `bindSelection(state)`, `onSelect`, `onActivate`. |
| `TreeView` | `tree(roots, children, labels)` | Expandable hierarchy over a virtualized list. Right and Left expand and collapse. `selectable()`, `expand(node)`, `collapse(node)`. |
| `KeyValueList` | `keyValues()` | Labelled readings: `row(key, value)` or `row(key, () -> value)`, read every frame with tabular digits. |
| `LineChart` | `lineChart(series)`, `sparkline(series)` | Lines and filled areas; `series(series, color, area)` adds more. A sparkline has no well, grid or labels. |
| `BarChart` | `barChart(series)` | One bar per value, drawn in one batch. Thin bars keep at least one device pixel, so spikes never vanish. `colors(value -> argb)`, `gap`. |

Charts share `max(value)` (a fixed scale; otherwise the scale follows the data on a slow spring and values above it are clipped, never silently rescaled), `grid`, `well`, `labels`, `unit` and `format`. Hovering shows the value under the pointer. A `Series` is anything with `size()` and `value(index)`: `Series.of(floats)`, `Series.of(list)`, or a `SampleBuffer`, a fixed-capacity history that never allocates when adding.

## Feedback

| Component | Created with | Notes |
|---|---|---|
| `ProgressBar` | `progress(fraction)`, `progress(() -> fraction)` | Glides to new values. `indeterminate()`, `tone(Tone)`, `thickness(u)`. Also accepts an observable. |
| `Spinner` | `spinner()` | For short unknown waits. `diameter`, `color`. A still pulsing ring under reduced motion. |
| `Skeleton` | `skeleton(width, height)` | A placeholder with a drifting highlight, the size of the content it stands for. |
| `Callout` | `callout(tone, title, message)` | Inline information that stays relevant, tinted by tone. `actions(buttons...)`. |
| `EmptyState` | `emptyState(icon, title, message)` | What a list or page shows when there is nothing to show. `action(element)`. |
| `Toasts` | `Toasts.show(root, tone, title[, message])` | Brief notifications in the bottom right. They stay four seconds, longer while hovered, and never take focus. |

## Overlays

| Component | Opened with | Notes |
|---|---|---|
| `Dialog` | `Dialog.confirm(title, message, confirmLabel, onConfirm)`, `Dialog.create(title)` | Modal. `message`, `content(element)`, `action(label, callback)`, `primaryAction`, `danger()` (focuses Cancel first), `required()` (Escape and outside clicks don't dismiss), `width`, `onDismiss`. `open(element)` or `open(root)`. Every action closes the dialog first, then runs. |
| `Menu` | `Menu.create()` | `item(label, action)`, `item(icon, label, action)`, then `shortcut(text)`, `disabled()`, `checked(boolean)`, `danger()` for the last item; `separator()`, `section(label)`. Show with `showBelow(anchor)`, `showAsDropdown(anchor)` or `showAt(root, x, y)`. `Menu.contextMenu(element, () -> menu)` opens one on right-click. Arrow keys, Home, End, Enter and Escape work. |
| `Popover` | `Popover.show(anchor, content[, side])` | Any content next to an element, closed by an outside click or Escape. |
| Tooltips | `element.tooltip(title)`, `tooltip(title, detail)`, `tooltip(() -> title, () -> detail)` | Shown after a short hover delay, immediately when moving between tooltipped elements. |

```java
Button button = button("Delete").variant(ButtonVariant.DANGER);
return button.onClick(() -> Dialog
    .confirm("Delete “" + world + "”?", "This cannot be undone.", "Delete", delete)
    .danger()
    .open(button));
```

## Minecraft

| Component | Created with | Notes |
|---|---|---|
| `ItemView` | `item(stack)`, `item(() -> stack)` | Drawn by Minecraft's item renderer, so models, glint and resource packs apply. `size(u)` (multiples of 16 stay crisp), `slot()` adds a slot frame, `decorations()` shows count and durability, `selected(boolean)`. Item stacks can't be created on the title screen in 26.3: check `ItemView.itemsAvailable()`. |
| `PlayerHead` | `playerHead(name)`, `PlayerHead.of(uuid)`, `PlayerHead.ofLocalPlayer()` | A face with the hat layer. Profiles resolve in the background; the default skin shows until then. Sizes that are multiples of 8 stay crisp. |
| `McText` | `minecraftText(component)` | A chat `Component` in Minecraft's font with its formatting, translations and resource-pack fonts. `scale`, `shadow`. |
| `KeyCap`, `KeybindField` | see above | Key bindings. |

Items and player heads are drawn by Minecraft and don't fade with opacity; during a fade they are hidden below half opacity.

## Dynamic content

| Component | Created with | Notes |
|---|---|---|
| `Each` | `each(items, key, builder)` | One element per item of an observable list, matched by key: items that stay keep their elements and state. For short lists; use `list` for long ones. |
| `Conditional` | `when(condition, builder)` | Content built the first time the condition holds, fading in and out, kept while hidden. |
| `AsyncContent` | `async(future, builder)` | A spinner until a `CompletableFuture` completes, then content built on the client thread, or an error callout. |

See [State](state.md) for examples.
