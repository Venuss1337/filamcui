package dev.wiktorfila.filamcui.demo.showcase;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.ButtonVariant;
import dev.wiktorfila.filamcui.components.Navigator;
import dev.wiktorfila.filamcui.components.PageSwitcher;
import dev.wiktorfila.filamcui.components.Sidebar;
import dev.wiktorfila.filamcui.components.Toasts;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Anchor;
import dev.wiktorfila.filamcui.screen.UiScreen;
import dev.wiktorfila.filamcui.state.State;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Tone;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icon;
import dev.wiktorfila.filamcui.ui.Icons;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Example: a multi-page settings application. A sidebar selects pages that slide past each other; the controls page
 * pushes a sub-page onto a navigator with breadcrumbs; settings are held in plain state objects.
 */
public final class SettingsExample extends UiScreen {
    enum Page {
        GENERAL("General", Icons.SETTINGS), VIDEO("Video", Icons.SUN), AUDIO("Audio", Icons.BELL),
        CONTROLS("Controls", Icons.KEYBOARD), ACCESSIBILITY("Accessibility", Icons.EYE), ABOUT("About", Icons.INFO);

        final String title;
        final Icon icon;

        Page(String title, Icon icon) {
            this.title = title;
            this.icon = icon;
        }
    }

    private final State<Page> page = State.of(Page.GENERAL);
    // Settings for the example, kept in memory only.
    private final State<Boolean> autosave = State.of(true);
    private final State<Boolean> tips = State.of(true);
    private final State<String> language = State.of("English (UK)");
    private final State<Float> renderDistance = State.of(12f);
    private final State<String> graphics = State.of("Fancy");
    private final State<Boolean> vsync = State.of(true);
    private final State<Float> master = State.of(80f);
    private final State<Float> music = State.of(45f);
    private final State<Boolean> subtitles = State.of(false);
    private final State<Float> sensitivity = State.of(100f);
    private final State<Boolean> invertMouse = State.of(false);
    private final State<Boolean> highContrast = State.of(false);
    private final State<Float> textScale = State.of(100f);

    public SettingsExample(Screen parent) {
        super(Component.literal("Settings example"), parent);
        setPausesGame(false);
    }

    @Override
    protected Element<?> build() {
        Sidebar<Page> navigation = sidebar();
        for (Page entry : Page.values()) {
            if (entry == Page.CONTROLS) navigation.section("Input");
            navigation.item(entry, entry.icon, entry.title);
        }
        navigation.bind(page).width(112);

        var header = column(
            row(icon(Icons.SETTINGS).iconSize(9), title("Settings"), spacer(),
                iconButton(Icons.CLOSE).variant(ButtonVariant.GHOST).tooltip("Close", "Esc").onClick(this::close)).gap(7).align(Align.CENTER),
            caption("An example application built with FilaMCUI. Changes are kept for this session only.")
        ).gap(3);

        var footer = row(
            button("Reset to defaults").variant(ButtonVariant.GHOST).leadingIcon(Icons.REFRESH).onClick(this::reset),
            spacer(),
            button("Done").variant(ButtonVariant.PRIMARY).onClick(this::close)
        ).gap(6);

        var pages = new PageSwitcher<>(List.of(Page.values()), page, this::buildPage).grow(1);
        var body = row(navigation, verticalSeparator(), pages).gap(14).align(Align.STRETCH).grow(1);
        return panel(header, separator(), body, separator(), footer)
            .gap(10).padding(16)
            .widthPercent(92).maxWidth(560).heightPercent(90).maxHeight(360)
            .anchor(Anchor.CENTER);
    }

    private Element<?> buildPage(Page entry) {
        return switch (entry) {
            case GENERAL -> settingsPage(
                Blocks.group("Game", null, column(
                    Blocks.setting("Autosave", "Save the world every five minutes", toggle().bind(autosave)),
                    Blocks.setting("Loading tips", "Show hints on loading screens", toggle().bind(tips)),
                    Blocks.setting("Language", "Interface language", select(List.of("English (UK)", "Deutsch", "Español", "Polski"), value -> value)
                        .bind(language).width(110))).gap(12)));
            case VIDEO -> settingsPage(
                Blocks.group("Rendering", null, column(
                    Blocks.setting("Render distance", "Further looks better and costs more",
                        slider(2, 32).step(1).bind(renderDistance).format(value -> Math.round(value) + " chunks").width(150)),
                    Blocks.setting("Graphics", "Detail of leaves, clouds and weather",
                        segmented(List.of("Fast", "Fancy", "Fabulous"), value -> value).bind(graphics).width(170)),
                    Blocks.setting("VSync", "Match the display's refresh rate", toggle().bind(vsync))).gap(12)));
            case AUDIO -> settingsPage(
                Blocks.group("Volume", null, column(
                    volume("Master", master), volume("Music", music),
                    Blocks.setting("Subtitles", "Show captions for sounds", toggle().bind(subtitles))).gap(12)));
            case CONTROLS -> controlsPage();
            case ACCESSIBILITY -> settingsPage(
                Blocks.group("Display", null, column(
                    Blocks.setting("High contrast", "Stronger borders and text", toggle().bind(highContrast)),
                    Blocks.setting("Text size", "Scales interface text",
                        slider(80, 150).step(10).bind(textScale).format(value -> Math.round(value) + "%").width(150)),
                    callout(Tone.ACCENT, "Reduced motion", "FilaMCUI interfaces follow one shared reduced motion preference.")
                ).gap(12)));
            case ABOUT -> settingsPage(
                Blocks.group("About", null, column(
                    keyValues().row("Example", "Settings").row("Framework", "FilaMCUI 2.0").row("Minecraft", "26.3")
                        .row("Frames per second", () -> String.valueOf(Minecraft.getInstance().getFps())),
                    caption("Every page is a scroll view; the sidebar selection glides between items.")).gap(10)));
        };
    }

    private Element<?> controlsPage() {
        Navigator[] navigator = new Navigator[1];
        var mouse = settingsPage(
            Blocks.group("Mouse", null, column(
                Blocks.setting("Sensitivity", "How far the camera turns", slider(1, 200).bind(sensitivity)
                    .format(value -> Math.round(value) + "%").width(150)),
                Blocks.setting("Invert mouse", "Move the camera up when moving the mouse down", toggle().bind(invertMouse))).gap(12)),
            Blocks.group("Keyboard", null, row(
                column(text("Key bindings").role(TextRole.BODY_STRONG), caption("Movement, inventory and more")).gap(2).shrink(1),
                spacer(),
                button("Customize").trailingIcon(Icons.CHEVRON_RIGHT).onClick(() -> navigator[0].push(Navigator.Page.of("Key bindings", this::keysPage)))
            ).gap(8).align(Align.CENTER)));
        navigator[0] = new Navigator(Navigator.Page.of("Controls", mouse));
        setNavigator(navigator[0]);
        return column(breadcrumbs(navigator[0]), navigator[0].grow(1)).gap(6).grow(1);
    }

    private Element<?> keysPage() {
        var options = Minecraft.getInstance().options;
        return settingsPage(Blocks.group("Movement", "Edits your real key bindings.", column(
            row(text("Forward"), spacer(), keybind(options.keyUp).width(90)).gap(8),
            row(text("Left"), spacer(), keybind(options.keyLeft).width(90)).gap(8),
            row(text("Back"), spacer(), keybind(options.keyDown).width(90)).gap(8),
            row(text("Right"), spacer(), keybind(options.keyRight).width(90)).gap(8),
            row(text("Jump"), spacer(), keybind(options.keyJump).width(90)).gap(8)).gap(8)));
    }

    private static Element<?> settingsPage(Element<?>... groups) {
        var column = column().gap(14);
        for (Element<?> group : groups) column.add(group);
        return scroll(column.padding(2, 8, 8, 2)).grow(1);
    }

    private static Element<?> volume(String name, State<Float> value) {
        return row(text(name).width(60), slider(0, 100).bind(value).format(v -> Math.round(v) + "%").grow(1)).gap(10);
    }

    private void reset() {
        autosave.set(true);
        tips.set(true);
        language.set("English (UK)");
        renderDistance.set(12f);
        graphics.set("Fancy");
        vsync.set(true);
        master.set(80f);
        music.set(45f);
        subtitles.set(false);
        sensitivity.set(100f);
        invertMouse.set(false);
        highContrast.set(false);
        textScale.set(100f);
        if (ui() != null) Toasts.show(ui(), Tone.NEUTRAL, "Settings reset", "Every page now shows its defaults.");
    }
}
