package dev.wiktorfila.filamcui.demo;

import dev.wiktorfila.filamcui.demo.showcase.FirstLightScreen;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.Screen;

/**
 * Opens showcase screens and captures screenshots at several GUI scales and window sizes, for visual review.
 * Runs only with {@code -Dfilamcui.showcaseTest=true} (the {@code runShowcaseTest} task), so the rendering
 * lifecycle test is unaffected. Screenshots go to {@code run/showcase-test/screenshots}.
 */
public final class ShowcaseTest implements FabricClientGameTest {
    static final boolean ENABLED = Boolean.getBoolean("filamcui.showcaseTest");

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ENABLED) return;
        context.getInput().resizeWindow(1600, 900);
        capture(context, "first-light", () -> new FirstLightScreen(null), new int[]{2, 3});
        context.setScreen(() -> null);
    }

    private static void capture(ClientGameTestContext context, String name, Supplier<Screen> screen, int[] scales) {
        for (int scale : scales) {
            context.runOnClient(client -> {
                client.options.guiScale().set(scale);
                client.resizeGui();
            });
            context.setScreen(screen::get);
            context.waitTicks(20);
            context.takeScreenshot(name + "-scale" + scale);
        }
    }
}
