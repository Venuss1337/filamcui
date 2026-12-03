package dev.wiktorfila.filamcui.demo.showcase;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.ButtonVariant;
import dev.wiktorfila.filamcui.components.Dialog;
import dev.wiktorfila.filamcui.components.ItemView;
import dev.wiktorfila.filamcui.components.ListView;
import dev.wiktorfila.filamcui.components.Toasts;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Anchor;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.screen.UiScreen;
import dev.wiktorfila.filamcui.state.State;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Themes;
import dev.wiktorfila.filamcui.style.Tone;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icons;
import dev.wiktorfila.filamcui.ui.PaintContext;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Example: a server browser in the Craft theme, which looks nothing like the default glass: Minecraft's pixel
 * font, square stone controls with bevelled light and hard shadows. It is the same components with another theme.
 * The servers are demonstration data.
 */
public final class CraftExample extends UiScreen {
    private final State<String> filter = State.of("");
    private final State<DemoData.Server> selected = State.of(null);
    private final State<String> tab = State.of("All");

    public CraftExample(Screen parent) {
        super(Component.literal("Craft theme example"), parent);
        setTheme(Themes.CRAFT);
        setPausesGame(false);
    }

    @Override
    protected Element<?> build() {
        ListView<DemoData.Server> list = list(DemoData.SERVERS, this::serverRow).selectable().bind(selected)
            .rowHeight(30).onActivate(server -> join(server));
        list.grow(1);
        list.watch(filter, text -> list.items(DemoData.SERVERS.stream()
            .filter(server -> server.name().toLowerCase(Locale.ROOT).contains(text.toLowerCase(Locale.ROOT))).toList()))
            .watch(tab, value -> list.items(value.equals("Favorites")
                ? DemoData.SERVERS.stream().filter(DemoData.Server::favorite).toList() : DemoData.SERVERS));

        var header = row(
            title("Play Multiplayer"),
            spacer(),
            segmented(List.of("All", "Favorites", "LAN"), value -> value).bind(tab).width(190)
        ).gap(10).align(Align.CENTER);

        var search = searchField().placeholder("Search servers").bind(filter).fillWidth();

        var join = button("Join Server").variant(ButtonVariant.PRIMARY).onClick(() -> {
            if (selected.get() != null) join(selected.get());
        });
        join.disabled(selected.map(server -> server == null));
        var delete = button("Delete").variant(ButtonVariant.DANGER);
        delete.disabled(selected.map(server -> server == null)).onClick(() -> Dialog
            .confirm("Delete server?", "\"" + selected.get().name() + "\" will be removed from your list.", "Delete",
                () -> Toasts.show(delete.root(), Tone.NEUTRAL, "Kept", "Demonstration data is never deleted."))
            .danger().open(delete));

        var actions = column(
            row(join.grow(1), button("Direct Connect").grow(1), button("Add Server").grow(1)).gap(6),
            row(button("Edit").disabled(selected.map(server -> server == null)).grow(1), delete.grow(1),
                button("Refresh").leadingIcon(Icons.REFRESH).grow(1), button("Back").onClick(this::close).grow(1)).gap(6)
        ).gap(6);

        return panel(header, search, list, actions)
            .gap(10).padding(14)
            .widthPercent(92).maxWidth(440).heightPercent(92).maxHeight(380)
            .anchor(Anchor.CENTER);
    }

    private Element<?> serverRow(DemoData.Server server) {
        Element<?> serverIcon = ItemView.itemsAvailable()
            ? item(new ItemStack(server.favorite() ? Items.DIAMOND_BLOCK : Items.GRASS_BLOCK)).size(16)
            : icon(Icons.SERVER).iconSize(14).secondary();
        return row(
            serverIcon,
            column(
                row(text(server.name()).singleLine(), server.favorite() ? icon(Icons.STAR).tone(Tone.WARNING) : spacer(0)).gap(4),
                text(server.address()).role(TextRole.CAPTION).tertiary().singleLine()
            ).gap(2).grow(1).shrink(1),
            column(text(server.players()).role(TextRole.CAPTION).secondary(), new PingBars(server.ping())).gap(3).align(Align.END)
        ).gap(8).align(Align.CENTER);
    }

    private void join(DemoData.Server server) {
        if (ui() != null) Toasts.show(ui(), Tone.ACCENT, "Joining " + server.name(), "Demonstration only: no connection is made.");
    }

    /** Five signal bars that fill by ping, green to red, as vanilla's connection icon does. */
    private static final class PingBars extends Element<PingBars> {
        private final int ping;

        PingBars(int ping) {
            this.ping = ping;
            tooltip(ping + " ms");
        }

        @Override
        protected Size measureContent(Constraints constraints) {
            return constraints.clamp(14, 8);
        }

        @Override
        protected void paint(PaintContext context) {
            int lit = ping < 30 ? 5 : ping < 60 ? 4 : ping < 100 ? 3 : ping < 200 ? 2 : 1;
            var colors = context.theme().colors();
            int color = lit >= 4 ? colors.success() : lit == 3 ? colors.warning() : colors.danger();
            for (int i = 0; i < 5; i++) {
                float height = 2 + i * 1.5f;
                context.rectangle(context.x() + i * 3, context.bottom() - height, 2, height, i < lit ? color : colors.textDisabled());
            }
        }
    }
}
