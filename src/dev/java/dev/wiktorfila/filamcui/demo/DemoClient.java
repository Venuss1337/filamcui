package dev.wiktorfila.filamcui.demo;

import static dev.wiktorfila.filamcui.components.Ui.*;

import com.mojang.blaze3d.platform.InputConstants;
import dev.wiktorfila.filamcui.components.SampleBuffer;
import dev.wiktorfila.filamcui.demo.showcase.ShowcaseScreen;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Anchor;
import dev.wiktorfila.filamcui.screen.UiHud;
import dev.wiktorfila.filamcui.screen.UiScreen;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * The development client. F8 opens the FilaMCUI showcase from anywhere; F9 opens the low-level rendering demo used
 * by the benchmark; F10 toggles a small example HUD built with {@link UiHud}.
 */
public final class DemoClient implements ClientModInitializer {
    /** Whether the example HUD shows. Off by default so it never appears in benchmark runs. */
    static boolean hudVisible = Boolean.getBoolean("filamcui.demoHud");

    @Override
    public void onInitializeClient() {
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("filamcui_demo", "demo"));
        var showcase = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.filamcui.demo", InputConstants.KEY_F8, category));
        var rendering = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.filamcui.rendering", InputConstants.KEY_F9, category));
        var hud = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.filamcui.hud", InputConstants.KEY_F10, category));

        // Key mappings only fire in game; on menus the keys are read from screen key events.
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof UiScreen || screen instanceof DemoScreen) return;
            ScreenKeyboardEvents.afterKeyPress(screen).register((current, key) -> {
                if (key.key() == InputConstants.KEY_F8) client.gui.setScreen(new ShowcaseScreen(current));
                if (key.key() == InputConstants.KEY_F9) client.gui.setScreen(new DemoScreen(current, () -> 2));
            });
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (showcase.consumeClick()) client.gui.setScreen(new ShowcaseScreen(client.gui.screen()));
            while (rendering.consumeClick()) client.gui.setScreen(new DemoScreen(client.gui.screen(), () -> 2));
            while (hud.consumeClick()) hudVisible = !hudVisible;
        });

        registerHud();

        if (Benchmark.ENABLED) {
            ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Benchmark.closeGpu());
            ClientTickEvents.END_CLIENT_TICK.register(client -> {
                if (!Benchmark.started() && client.gui.overlay() == null && client.gui.screen() != null) {
                    Benchmark.start();
                    client.gui.setScreen(new DemoScreen(client.gui.screen(), Benchmark::mode));
                }
            });
        }
    }

    /** A compact frame-rate HUD in clear glass, as FilaScope's is: the same components, used as an overlay. */
    private static void registerHud() {
        SampleBuffer frames = new SampleBuffer(90);
        UiHud.register(Identifier.fromNamespaceAndPath("filamcui_demo", "hud"), () -> column(
                row(text(() -> String.valueOf(Minecraft.getInstance().getFps())).role(TextRole.HEADLINE),
                    label("FPS"), spacer(),
                    text(() -> String.format(java.util.Locale.ROOT, "%.1f", frames.latest())).role(TextRole.VALUE),
                    label("MS")).gap(4).align(Align.BASELINE),
                sparkline(frames).size(96, 14)
            ).gap(3).styleSlot(Slots.HUD).anchor(Anchor.TOP_LEFT).margin(8)
                .watch(() -> Minecraft.getInstance().getFrameTimeNs(), nanos -> frames.add(nanos / 1e6f)))
            .visibleWhen(() -> hudVisible);
    }
}
