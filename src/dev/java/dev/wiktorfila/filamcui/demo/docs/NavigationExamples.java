package dev.wiktorfila.filamcui.demo.docs;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.Navigator;
import dev.wiktorfila.filamcui.components.PageSwitcher;
import dev.wiktorfila.filamcui.components.Sidebar;
import dev.wiktorfila.filamcui.layout.Anchor;
import dev.wiktorfila.filamcui.screen.UiScreen;
import dev.wiktorfila.filamcui.state.State;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icons;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** docs/navigation.md */
final class NavigationExamples {
    private NavigationExamples() {}

    enum Page { GENERAL, VIDEO, AUDIO, CONTROLS }

    // navigation: sidebar and pages
    static Element<?> settings() {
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
    }

    static Element<?> pageFor(Page page) {
        return scroll(column(title(page.name().charAt(0) + page.name().substring(1).toLowerCase())).gap(8));
    }

    // navigation: tabs
    static Element<?> tabs() {
        return tabView(List.of("Overview", "Players", "Log"), title -> title, title -> text(title + " content"));
    }

    // navigation: drill-down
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
}
