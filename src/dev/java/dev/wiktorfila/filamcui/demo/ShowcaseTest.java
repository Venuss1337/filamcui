package dev.wiktorfila.filamcui.demo;

import dev.wiktorfila.filamcui.components.Dialog;
import dev.wiktorfila.filamcui.components.Menu;
import dev.wiktorfila.filamcui.demo.showcase.CraftExample;
import dev.wiktorfila.filamcui.demo.showcase.DashboardExample;
import dev.wiktorfila.filamcui.demo.showcase.MenuExample;
import dev.wiktorfila.filamcui.demo.showcase.SettingsExample;
import dev.wiktorfila.filamcui.demo.showcase.ShowcaseScreen;
import dev.wiktorfila.filamcui.screen.UiScreen;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.style.Themes;
import dev.wiktorfila.filamcui.ui.UiRoot;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.Screen;

/**
 * Opens the showcase and its examples and saves screenshots for visual review: every section, other themes,
 * several GUI scales and window sizes, open overlays, and scenes in a world with the example HUD. Runs only with
 * {@code -Dfilamcui.showcaseTest=true} (the {@code runShowcaseTest} task). Screenshots go to
 * {@code run/showcase-test/screenshots}.
 */
public final class ShowcaseTest implements FabricClientGameTest {
    static final boolean ENABLED = Boolean.getBoolean("filamcui.showcaseTest");
    private static final String[] SECTIONS = {"OVERVIEW", "CONTROLS", "FORMS", "TYPOGRAPHY", "LAYOUT", "DATA", "OVERLAYS",
        "MOTION", "STATE", "CUSTOM", "MINECRAFT", "EXAMPLES"};

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ENABLED) return;
        context.getInput().resizeWindow(1600, 900);
        scale(context, 2);

        // Every section in the default theme, over the title panorama.
        for (String section : SECTIONS) {
            show(context, "section-" + section.toLowerCase(), () -> ShowcaseScreen.at(null, section, Themes.FILA));
        }
        // The same components in the other themes.
        for (Theme theme : new Theme[]{Themes.GRAPHITE, Themes.PAPER, Themes.CRAFT}) {
            show(context, "theme-" + theme.name().toLowerCase() + "-controls", () -> ShowcaseScreen.at(null, "CONTROLS", theme));
            show(context, "theme-" + theme.name().toLowerCase() + "-overview", () -> ShowcaseScreen.at(null, "OVERVIEW", theme));
        }
        // The examples.
        show(context, "example-settings", () -> new SettingsExample(null));
        show(context, "example-menu", () -> new MenuExample(null));
        show(context, "example-dashboard", () -> new DashboardExample(null));
        show(context, "example-craft", () -> new CraftExample(null));

        // Overlays opened in code: a dialog and a menu.
        // Screens must be created on the client thread.
        UiScreen overlays = context.computeOnClient(client -> ShowcaseScreen.at(null, "OVERLAYS", Themes.FILA));
        context.setScreen(() -> overlays);
        context.waitTicks(15);
        context.runOnClient(client -> {
            UiRoot root = overlays.ui();
            if (root != null) Dialog.confirm("Delete “Lantern Valley”?", "The world and its backups will be removed.", "Delete", () -> {})
                .danger().open(root);
        });
        context.waitTicks(12);
        context.takeScreenshot("overlay-dialog");
        context.runOnClient(client -> {
            UiRoot root = overlays.ui();
            if (root != null && root.topOverlay() != null) root.topOverlay().close();
            if (root != null) Menu.create().item("Rename", () -> {}).shortcut("F2").item("Duplicate", () -> {}).separator()
                .item("Delete", () -> {}).danger().showAt(root, 420, 160);
        });
        context.waitTicks(12);
        context.takeScreenshot("overlay-menu");

        // Other GUI scales and a small window.
        scale(context, 3);
        show(context, "scale3-overview", () -> ShowcaseScreen.at(null, "OVERVIEW", Themes.FILA));
        show(context, "scale3-controls", () -> ShowcaseScreen.at(null, "CONTROLS", Themes.FILA));
        scale(context, 4);
        show(context, "scale4-settings", () -> new SettingsExample(null));
        scale(context, 2);
        context.getInput().resizeWindow(854, 480);
        context.waitTicks(5);
        show(context, "small-window-overview", () -> ShowcaseScreen.at(null, "OVERVIEW", Themes.FILA));
        show(context, "small-window-dashboard", () -> new DashboardExample(null));
        context.getInput().resizeWindow(1600, 900);
        context.waitTicks(5);

        // In a world: the HUD, and screens over the game.
        try (var world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            context.runOnClient(client -> DemoClient.hudVisible = true);
            context.setScreen(() -> null);
            context.waitTicks(40);
            context.takeScreenshot("world-hud");
            show(context, "world-dashboard", () -> new DashboardExample(null));
            show(context, "world-minecraft", () -> ShowcaseScreen.at(null, "MINECRAFT", Themes.FILA));
            show(context, "world-data", () -> ShowcaseScreen.at(null, "DATA", Themes.FILA));
            context.runOnClient(client -> DemoClient.hudVisible = false);
            context.setScreen(() -> null);
        }
    }

    private static void scale(ClientGameTestContext context, int scale) {
        context.runOnClient(client -> {
            client.options.guiScale().set(scale);
            client.resizeGui();
        });
        context.waitTicks(3);
    }

    private static void show(ClientGameTestContext context, String name, Supplier<Screen> screen) {
        context.setScreen(screen::get);
        // Long enough for the opening animation, lazy content and the first chart samples.
        context.waitTicks(25);
        context.takeScreenshot(name);
    }
}
