# Navigation

FilaMCUI has building blocks for each kind of navigation. They combine: a screen can have a sidebar whose pages contain tabs, one of which drills down with a navigator.

| Need | Use |
|---|---|
| A few views of the same thing | `tabs` with your own content, or `tabView` |
| An application with many pages | `Sidebar` and `PageSwitcher` |
| Drilling into details and back | `Navigator` and `breadcrumbs` |
| Long result sets | `pagination` |
| Separate tasks | Separate screens, each returning to its parent |

## Sidebar and pages

`PageSwitcher` shows one page per value of an observable selection, sliding in the direction of the page's position in the order. Pages are built the first time they are shown and kept, so their scroll position and inputs survive switching away and back.

```java
State<Page> page = State.of(Page.GENERAL);
Sidebar<Page> sidebar = new Sidebar<Page>()
    .item(Page.GENERAL, Icons.SETTINGS, "General")
    .item(Page.VIDEO, Icons.SUN, "Video")
    .item(Page.AUDIO, Icons.BELL, "Audio")
    .section("Input")
    .item(Page.CONTROLS, Icons.KEYBOARD, "Controls")
    .bind(page);
var pages = new PageSwitcher<>(List.of(Page.values()), page, NavigationExamples::pageFor);
return row(sidebar.width(150), verticalSeparator(), pages.grow(1)).gap(12);
```

The selection is plain state, so anything can change the page: a button on the overview, a search result, a key.

## Tabs

```java
tabView(List.of("Overview", "Players", "Log"), title -> title, title -> text(title + " content"));
```

`tabView` is `tabs` above a `PageSwitcher`; `tabs()` and `selection()` give access to both. Use `tabs(...)` alone when the content isn't a set of pages, such as a filter above one list.

## Drill-down

A `Navigator` is a stack of pages with sliding transitions. Pages beneath the current one stay alive, keeping their state; popped pages are discarded.

```java
static final class ServerScreen extends UiScreen {
    private Navigator navigator;

    ServerScreen(Screen parent) {
        super(Component.literal("Servers"), parent);
    }

    @Override
    protected Element<?> build() {
        navigator = navigator("Servers", this::serverList);
        setNavigator(navigator); // Escape goes back a page before it closes the screen.
        return panel(breadcrumbs(navigator), navigator.grow(1))
            .gap(8).width(320).height(220).anchor(Anchor.CENTER);
    }

    private Element<?> serverList() {
        return column(
            button("Lantern Valley").onClick(() -> navigator.push(Navigator.Page.of("Lantern Valley", () -> details("Lantern Valley"))))
        ).gap(4);
    }

    private Element<?> details(String server) {
        return column(title(server), text("84 / 200 players")).gap(4);
    }
}
```

| Method | Effect |
|---|---|
| `push(page)` | Shows a new page, sliding in from the right. |
| `back()` | Returns to the previous page; false at the first page. The mouse back button does the same. |
| `backTo(index)` | Returns to an earlier page, as breadcrumbs do. |
| `replace(page)` | Swaps the current page without growing the stack. |
| `reset(page)` | Clears the stack and starts again. |
| `transition(Transition)` | `SLIDE` (default), `FADE` or `NONE`. |
| `onNavigate(listener)` | Called after every change. |

`Navigator.Page.of(title, builder)` builds the content when the page is first shown; `Page.of(title, element)` takes ready content.

## Between screens

Each `UiScreen` takes the screen to return to. Opening a vanilla screen from yours works the same way: pass `this` as its parent, and Minecraft returns to your screen, which re-attaches its tree with state intact. `VanillaActions` opens common vanilla screens correctly; see [Vanilla integration](vanilla-integration.md).
