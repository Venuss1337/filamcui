package dev.wiktorfila.filamcui.demo.showcase;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.ButtonVariant;
import dev.wiktorfila.filamcui.components.Toasts;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Track;
import dev.wiktorfila.filamcui.state.State;
import dev.wiktorfila.filamcui.style.Tone;
import dev.wiktorfila.filamcui.ui.Element;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;

/** Text input, validation, numbers, suggestions, key bindings and colors, arranged as a realistic form. */
final class FormsSection {
    private FormsSection() {}

    private static final Pattern ADDRESS = Pattern.compile("[A-Za-z0-9.-]+(:\\d{1,5})?");

    static Element<?> build() {
        State<String> name = State.of("Lantern Valley");
        State<String> address = State.of("");

        var nameField = textField().bind(name).maxLength(32)
            .validate(text -> text.isBlank() ? "Give the server a name" : null);
        var addressField = textField().placeholder("play.example.net").bind(address)
            .validate(text -> text.isEmpty() || ADDRESS.matcher(text).matches() ? null : "Use a host name or IP address, with an optional port");

        var form = grid(
            field("Server name", nameField).help("Shown in your server list"),
            field("Address", addressField).help("Host name or IP address"),
            field("Resource pack", select(List.of("Prompt", "Enabled", "Disabled"), value -> value).value("Prompt")),
            field("Player limit", numberField(1, 500).step(1).value(20.0)),
            field("Favorite item", comboBox(List.of("minecraft:diamond", "minecraft:emerald", "minecraft:elytra",
                "minecraft:netherite_ingot", "minecraft:totem_of_undying")).placeholder("minecraft:…")),
            field("Password", textField().password(true).placeholder("Optional"))
        ).columns(Track.flex(1), Track.flex(1)).gap(12, 14);

        var actions = row(
            spacer(),
            button("Cancel").variant(ButtonVariant.GHOST),
            button("Save server").variant(ButtonVariant.PRIMARY).onClick(() -> {
                var root = nameField.root();
                if (root == null) return;
                if (nameField.error() != null || addressField.error() != null) {
                    Toasts.show(root, Tone.DANGER, "Check the form", "Some fields need attention.");
                } else {
                    Toasts.show(root, Tone.SUCCESS, "Saved", name.get() + " was added to your servers.");
                }
            })
        ).gap(6);

        var search = column(searchField().width(220), caption("Search fields have an icon and a clear button.")).gap(5);

        var keys = column(
            row(caption("Open inventory"), spacer(), keybind(Minecraft.getInstance().options.keyInventory)).gap(8),
            row(caption("Toggle perspective"), spacer(), keybind(Minecraft.getInstance().options.keyTogglePerspective)).gap(8),
            caption("These edit your real key bindings. Click one, then press a key; Escape cancels.")
        ).gap(6);

        var colors = row(colorPicker(), column(caption("The picker is built from ordinary gradients: a "
            + "saturation and brightness square, a hue strip and a hex field.").maxWidth(150)).gap(4))
            .gap(14).align(Align.START);

        return Blocks.page("Forms", "Fields validate as you type and show their error under the input.",
            Blocks.group("Add a server", null, column(form, actions).gap(12)),
            Blocks.group("Search", null, search),
            Blocks.group("Key bindings", null, keys),
            Blocks.group("Color", null, colors));
    }
}
