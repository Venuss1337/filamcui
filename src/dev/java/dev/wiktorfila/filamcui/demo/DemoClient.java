package dev.wiktorfila.filamcui.demo;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class DemoClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("filamcui_demo", "demo"));
        var demo = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.filamcui.demo", InputConstants.KEY_F8, category));
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof DemoScreen)) {
                ScreenKeyboardEvents.afterKeyPress(screen).register((current, key) -> {
                    if (key.key() == InputConstants.KEY_F8) client.gui.setScreen(new DemoScreen(current, () -> 2));
                });
            }
        });
        if (Benchmark.ENABLED) {
            ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Benchmark.closeGpu());
            ClientTickEvents.END_CLIENT_TICK.register(client -> {
                if (!Benchmark.started() && client.gui.overlay() == null && client.gui.screen() != null) {
                    Benchmark.start();
                    client.gui.setScreen(new DemoScreen(client.gui.screen(), Benchmark::mode));
                }
            });
        }
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (demo.consumeClick() && !(client.gui.screen() instanceof DemoScreen)) {
                client.gui.setScreen(new DemoScreen(client.gui.screen(), () -> 2));
            }
        });
    }
}
