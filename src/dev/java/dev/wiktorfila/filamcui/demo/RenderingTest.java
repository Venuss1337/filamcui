package dev.wiktorfila.filamcui.demo;

import dev.wiktorfila.filamcui.internal.Backdrop;
import dev.wiktorfila.filamcui.internal.Fonts;
import dev.wiktorfila.filamcui.internal.GlyphAtlas;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;

public final class RenderingTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        // The showcase test shares this entrypoint list; each test runs only in its own task.
        if (ShowcaseTest.ENABLED) return;
        TestWorldSave save;
        try (var world = context.worldBuilder().create()) {
            save = world.getWorldSave();
            world.getConnection().waitForChunksRender();
            verifyGlass(context, "world-first");
            context.setScreen(() -> null);
            context.waitFor(client -> Backdrop.estimatedBytes() == 0);
        }
        context.waitFor(client -> client.level == null && Backdrop.estimatedBytes() == 0);
        // Glyph pages outlive a screen but are released after a long text-free period.
        context.waitFor(client -> GlyphAtlas.pages() == 0, 2400);
        try (var world = save.open()) {
            world.getConnection().waitForChunksRender();
            verifyGlass(context, "world-rejoined");
        }
        context.waitFor(client -> client.level == null && Backdrop.estimatedBytes() == 0);
        // A resource reload releases faces and glyphs. Text reloads them on next use.
        context.setScreen(() -> new DemoScreen(null, () -> 2));
        context.waitFor(client -> GlyphAtlas.pages() > 0 && Fonts.loaded() > 0);
        context.runOnClient(client -> client.reloadResourcePacks());
        context.waitFor(client -> client.gui.overlay() == null, 2400);
        context.waitFor(client -> GlyphAtlas.pages() > 0);
        context.takeScreenshot("after-reload");
        context.setScreen(() -> null);
    }

    private static void verifyGlass(ClientGameTestContext context, String screenshot) {
        context.setScreen(() -> new DemoScreen(null, () -> 2));
        context.waitFor(client -> Backdrop.estimatedBytes() > 0 && GlyphAtlas.pages() > 0 && Fonts.loaded() > 0);
        context.takeScreenshot(screenshot);
    }
}
