# Getting started

This page adds FilaMCUI to a Fabric mod and builds a settings screen with a toggle, a slider, a select and a text field.

## Requirements

| | Version |
|---|---|
| Minecraft | 26.3 |
| Fabric Loader | 0.20.1 or newer |
| Fabric API | 0.167.0+26.3 or newer |
| Java | 25 |

FilaMCUI runs on the client. It works on Minecraft's OpenGL and Vulkan backends.

## Add the dependency

Releases are published as JARs on [GitHub Releases](https://github.com/Venuss1337/filamcui/releases). Add the release location as an Ivy repository and nest the library in your mod with Loom's `include`, so players install only your mod:

```groovy
repositories {
    ivy {
        url = uri('https://github.com/Venuss1337/filamcui/releases/download/')
        patternLayout { artifact 'v[revision]/[module]-[revision](-[classifier]).[ext]' }
        metadataSources { artifact() }
        content { includeModule('dev.wiktorfila', 'filamcui') }
    }
}

dependencies {
    implementation 'dev.wiktorfila:filamcui:2.0.0'
    include 'dev.wiktorfila:filamcui:2.0.0'
}
```

Declare the dependency in `fabric.mod.json`:

```json
"depends": {
  "filamcui": ">=2.0.0"
}
```

FilaMCUI registers its shaders, mixins and reload listener through its own entrypoint. There is nothing to initialise.

> Until 2.0.0 is released, build the library from this branch with `./gradlew build` and depend on the JAR in `build/libs`, or include the repository in a Gradle composite build.

## A first screen

Subclass `UiScreen` and return the interface from `build()`. The static methods of `Ui` create components; import them statically.

```java
import static dev.wiktorfila.filamcui.components.Ui.*;

static final class SettingsScreen extends UiScreen {
    private final State<String> name = State.of("");

    SettingsScreen(Screen parent) {
        super(Component.literal("My mod settings"), parent);
    }

    @Override
    protected Element<?> build() {
        return panel(
            row(icon(Icons.SETTINGS), title("My mod"), spacer(),
                iconButton(Icons.CLOSE).variant(ButtonVariant.GHOST).tooltip("Close", "Esc").onClick(this::close)
            ).gap(8).align(Align.CENTER),
            separator(),
            row(column(text("Particles"), caption("Show effects around the player")).gap(2).grow(1),
                toggle().bind(() -> CONFIG.particles, value -> CONFIG.particles = value)),
            row(text("Volume").grow(1),
                slider(0, 1).bind(() -> CONFIG.volume, value -> CONFIG.volume = value).width(120)),
            row(text("Quality").grow(1),
                select(List.of("Low", "Medium", "High"), quality -> quality)
                    .bind(() -> CONFIG.quality, value -> CONFIG.quality = value).width(120)),
            field("Display name", textField().placeholder("Steve").bind(name)),
            row(spacer(), button("Done").variant(ButtonVariant.PRIMARY).onClick(this::close))
        ).gap(10).width(300).anchor(Anchor.CENTER);
    }
}
```

What this does:

- `panel(...)` is a column with the theme's panel style: frosted glass in the default theme.
- `row` and `column` are flex containers. `grow(1)` takes the leftover space, so each control sits at the right edge.
- `bind(getter, setter)` connects a control to your own object. The control reads the getter once per frame and calls the setter when the player changes the value, so `CONFIG` stays the single source of truth.
- `State.of("")` is an observable value that the text field edits.
- `anchor(Anchor.CENTER)` positions the panel in the middle of the screen.
- `close()` plays the closing animation and returns to `parent`.

Keyboard support is built in: Tab moves between controls, Space and Enter activate them, Escape closes the screen, and the narrator reads the focused control.

## Open it

Open a screen with `client.gui.setScreen(...)`. A key mapping is the usual way:

```java
static final class Client implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("yourmod", "keys"));
        var open = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.yourmod.settings", InputConstants.KEY_K, category));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.consumeClick()) client.gui.setScreen(new SettingsScreen(client.gui.screen()));
        });
    }
}
```

Small screens don't need a subclass:

```java
static Screen quickScreen(Screen parent) {
    return UiScreen.create(Component.literal("Hello"), parent, screen ->
        panel(title("Hello"), text("Built without a subclass."), button("Close").onClick(screen::close))
            .gap(8).anchor(Anchor.CENTER));
}
```

## Next steps

- [Core concepts](concepts.md) explains how elements, frames and layout fit together.
- [Components](components.md) lists everything `Ui` can create.
- Run the showcase: `./gradlew runDemo`, then press F8 in game or on the title screen. It demonstrates every component, theme and example interface, and its source in `src/dev` uses only the public API.
