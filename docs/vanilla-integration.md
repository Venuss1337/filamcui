# Vanilla integration

FilaMCUI can replace vanilla screens such as the title screen and the pause menu with your own. Replacement is **opt-in**: nothing changes unless a mod registers a replacement, and a mod should only register one when its player chose that in its settings.

## Replacing a screen

Build the replacement as a normal `UiScreen`, and perform game actions by opening the vanilla screens with `VanillaActions`, so the game's own world list, server list, options and disconnect logic do the work:

```java
static final class MyTitleScreen extends UiScreen {
    MyTitleScreen() {
        super(Component.translatable("narrator.screen.title"));
    }

    /** Nothing is behind the title screen, so Escape must not close it. */
    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    protected Element<?> build() {
        return column(
            title("My modpack"),
            button("Singleplayer").variant(ButtonVariant.PRIMARY).onClick(() -> VanillaActions.openSingleplayer(this)),
            button("Multiplayer").onClick(() -> VanillaActions.openMultiplayer(this)),
            button("Options").leadingIcon(Icons.SETTINGS).onClick(() -> VanillaActions.openOptions(this)),
            button("Classic menu").variant(ButtonVariant.GHOST).onClick(() -> ScreenReplacements.openOriginal(new TitleScreen())),
            button("Quit").variant(ButtonVariant.GHOST).onClick(VanillaActions::quitGame)
        ).gap(6).width(160).anchor(Anchor.CENTER);
    }
}
```

Register it when your setting is on, and remove it when it's turned off:

```java
static void replaceTitleScreen(boolean enabled) {
    if (enabled) ScreenReplacements.replace(TitleScreen.class, original -> new MyTitleScreen());
    else ScreenReplacements.remove(TitleScreen.class);
}
```

A pause menu works the same way:

```java
ScreenReplacements.replace(PauseScreen.class, original -> UiScreen.create(Component.translatable("menu.game"), null,
    screen -> column(
        title("Paused"),
        button("Back to game").variant(ButtonVariant.PRIMARY).onClick(VanillaActions::returnToGame),
        button("Advancements").onClick(() -> VanillaActions.openAdvancements(screen)),
        button("Options").onClick(() -> VanillaActions.openOptions(screen)),
        button(VanillaActions.isLocalWorld() ? "Save and quit" : "Disconnect").variant(ButtonVariant.DANGER)
            .onClick(() -> VanillaActions.disconnect(screen))
    ).gap(6).width(180).anchor(Anchor.CENTER)));
```

## Rules

- **Exact classes only.** A replacement for `TitleScreen` never replaces a subclass, so other mods' screens that extend vanilla ones keep working.
- **One owner per screen.** A second registration for the same class is refused (`replace` returns false and logs a warning). Check `ScreenReplacements.isReplaced(type)` before offering your replacement as an option.
- **Declining.** A factory may return `null` or the original screen to show vanilla's.
- **The F3+Esc pause**, a `PauseScreen` without its menu, is never replaced.
- **Classic menu.** `ScreenReplacements.openOriginal(screen)` shows a vanilla screen once, bypassing the replacement.
- **Don't replace container screens** (inventories, chests, furnaces). They are backed by server menus and their slots; replacing them is outside what this mechanism is for.

## Vanilla actions

| Method | Opens |
|---|---|
| `openSingleplayer(parent)` | The world list. |
| `openMultiplayer(parent)` | The server list, with the multiplayer safety notice first if the player hasn't dismissed it. |
| `openRealms(parent)` | Realms. |
| `openOptions(parent)`, `openLanguage(parent)`, `openAccessibility(parent)` | Settings screens. |
| `openAdvancements(parent)`, `openStatistics(parent)` | In-game screens. |
| `returnToGame()` | Closes the menu and resumes. |
| `disconnect(current)` | Saves and quits a local world or disconnects from a server, as the pause menu does. |
| `isLocalWorld()` | Whether the current world is singleplayer, for labelling. |
| `quitGame()` | Quits Minecraft. |

## How it works

A mixin on `Gui.setScreen` passes every screen Minecraft is about to show, including the title screen it creates itself, to `ScreenReplacements.apply`. Without registrations this is one map lookup. The showcase's Examples section has a switch that registers its redesigned title menu for the session.
