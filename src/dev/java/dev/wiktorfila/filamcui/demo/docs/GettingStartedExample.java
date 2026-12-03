package dev.wiktorfila.filamcui.demo.docs;

import static dev.wiktorfila.filamcui.components.Ui.*;

import com.mojang.blaze3d.platform.InputConstants;
import dev.wiktorfila.filamcui.components.ButtonVariant;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Anchor;
import dev.wiktorfila.filamcui.screen.UiScreen;
import dev.wiktorfila.filamcui.state.State;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icons;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** docs/getting-started.md */
final class GettingStartedExample {
    private GettingStartedExample() {}

    // A settings object your mod already has. The interface reads and writes it through bindings.
    static final class Config {
        boolean particles = true;
        float volume = 0.8f;
        String quality = "High";
    }

    static final Config CONFIG = new Config();

    // getting-started: first screen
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

    // getting-started: open with a key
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

    // getting-started: a screen without a subclass
    static Screen quickScreen(Screen parent) {
        return UiScreen.create(Component.literal("Hello"), parent, screen ->
            panel(title("Hello"), text("Built without a subclass."), button("Close").onClick(screen::close))
                .gap(8).anchor(Anchor.CENTER));
    }
}
