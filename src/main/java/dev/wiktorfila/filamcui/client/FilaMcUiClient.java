package dev.wiktorfila.filamcui.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.wiktorfila.filamcui.internal.Backdrop;
import dev.wiktorfila.filamcui.internal.Fonts;
import dev.wiktorfila.filamcui.internal.Pipelines;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

public final class FilaMcUiClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Pipelines.register();
        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(
            Identifier.fromNamespaceAndPath("filamcui", "backdrop"), (ResourceManagerReloadListener) this::reload);
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            try {
                Backdrop.close();
            } finally {
                Fonts.close();
            }
        });
    }

    private void reload(ResourceManager resources) {
        if (RenderSystem.tryGetDevice() == null) return;
        try {
            Backdrop.close();
        } finally {
            // Resource packs can replace font files. Faces and glyphs reload on next use.
            Fonts.close();
        }
    }
}
