package dev.wiktorfila.filamcui.demo.showcase;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.ButtonVariant;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.screen.ScreenReplacements;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icon;
import dev.wiktorfila.filamcui.ui.Icons;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

/** Four complete example interfaces, and the opt-in title screen replacement. */
final class ExamplesSection {
    private ExamplesSection() {}

    static Element<?> build(ShowcaseScreen showcase) {
        var examples = grid(
            example(Icons.SETTINGS, "Settings", "A multi-page settings app with a sidebar, sliding pages and a nested navigator.",
                () -> new SettingsExample(showcase)),
            example(Icons.HOME, "Title menu", "A redesigned main menu that opens the real vanilla screens.",
                () -> new MenuExample(showcase)),
            example(Icons.CHART, "Frame monitor", "A FilaScope-style dashboard with live frame data from this game.",
                () -> new DashboardExample(showcase)),
            example(Icons.CUBE, "Craft theme", "A server browser in a completely different visual identity.",
                () -> new CraftExample(showcase))
        ).responsiveColumns(150).gap(12);

        var replacement = Blocks.setting("Replace the title screen",
            "Registers the example menu with ScreenReplacements for this session. Opt-in: nothing is replaced unless a mod asks.",
            toggle().bind(() -> ScreenReplacements.isReplaced(TitleScreen.class), on -> {
                if (on) ScreenReplacements.replace(TitleScreen.class, vanilla -> new MenuExample(null));
                else ScreenReplacements.remove(TitleScreen.class);
            }));

        return Blocks.page("Examples", "Complete interfaces built with the same public API as everything else.",
            Blocks.group("Applications", null, examples),
            Blocks.group("Vanilla integration", null, replacement));
    }

    private static Element<?> example(Icon icon, String title, String description, Supplier<Screen> screen) {
        return column(
            row(icon(icon).iconSize(9).secondary(), text(title).role(TextRole.HEADING)).gap(6).align(Align.CENTER),
            caption(description),
            button("Open").variant(ButtonVariant.TINTED).trailingIcon(Icons.ARROW_RIGHT)
                .onClick(() -> Minecraft.getInstance().gui.setScreen(screen.get())).margin(4, 0, 0, 0).alignSelf(Align.START)
        ).gap(5).styleSlot(Slots.CARD).padding(10);
    }
}
