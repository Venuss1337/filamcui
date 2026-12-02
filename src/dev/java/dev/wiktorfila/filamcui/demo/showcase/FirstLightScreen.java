package dev.wiktorfila.filamcui.demo.showcase;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.ButtonVariant;
import dev.wiktorfila.filamcui.layout.Anchor;
import dev.wiktorfila.filamcui.layout.Justify;
import dev.wiktorfila.filamcui.screen.UiScreen;
import dev.wiktorfila.filamcui.state.State;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icons;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A first rendering check of the component layer: a settings-like panel built only with the public API. */
public final class FirstLightScreen extends UiScreen {
    private final State<Boolean> notifications = State.of(true);
    private final State<Boolean> sounds = State.of(false);

    public FirstLightScreen(Screen parent) {
        super(Component.literal("FilaMCUI first light"), parent);
        setPausesGame(false);
    }

    @Override
    protected Element<?> build() {
        return panel(
            row(icon(Icons.SETTINGS), title("Settings")).gap(6),
            caption("Built with FilaMCUI 2 components only"),
            separator(),
            label("NOTIFICATIONS"),
            row(column(text("Enable notifications"), caption("Show a toast when a world finishes saving")).gap(2).shrink(1),
                spacer(), toggle().bind(notifications)).gap(8),
            row(column(text("Play sounds"), caption("Uses the vanilla click sound")).gap(2).shrink(1),
                spacer(), toggle().bind(sounds)).gap(8),
            checkbox("Show coordinates in the HUD"),
            radioGroup(List.of("Compact", "Comfortable", "Spacious"), value -> value).horizontal(),
            separator(),
            row(button("Cancel").variant(ButtonVariant.GHOST),
                button("Reset").variant(ButtonVariant.OUTLINED).leadingIcon(Icons.REFRESH),
                spacer(),
                button("Delete").variant(ButtonVariant.DANGER).leadingIcon(Icons.TRASH),
                button("Save").variant(ButtonVariant.PRIMARY).onClick(this::close)).gap(6),
            row(button("Tinted").variant(ButtonVariant.TINTED), button("Secondary"),
                iconButton(Icons.SEARCH).tooltip("Search", "Find a setting by name"),
                iconButton(Icons.MORE).variant(ButtonVariant.GHOST).tooltip("More")).gap(6).justify(Justify.START)
        ).gap(10).width(300).anchor(Anchor.CENTER);
    }
}
