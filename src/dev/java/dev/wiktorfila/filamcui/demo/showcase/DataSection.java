package dev.wiktorfila.filamcui.demo.showcase;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.SampleBuffer;
import dev.wiktorfila.filamcui.components.Table;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Track;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Tone;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icons;
import java.util.Comparator;
import net.minecraft.client.Minecraft;

/** Tables, a virtualized list, a tree, readings and charts. */
final class DataSection {
    private DataSection() {}

    static Element<?> build() {
        Table<DemoData.Server> servers = table(DemoData.SERVERS)
            .column(Table.Column.<DemoData.Server>text("Server", DemoData.Server::name)
                .width(Track.flex(1)).sortBy(Comparator.comparing(DemoData.Server::name)))
            .column(Table.Column.<DemoData.Server>text("Players", DemoData.Server::players).width(56).alignRight()
                .sortBy(Comparator.comparingInt(DemoData.Server::online)))
            .column(Table.Column.<DemoData.Server>text("Ping", server -> server.ping() + " ms").width(44).alignRight()
                .sortBy(Comparator.comparingInt(DemoData.Server::ping)))
            .column(Table.Column.<DemoData.Server>element("", server -> server.online() == 0
                ? badge("Empty") : server.ping() > 100 ? badge("Slow").tone(Tone.WARNING) : badge("Online").tone(Tone.SUCCESS))
                .width(52))
            .selectable();
        servers.height(132);

        var many = list(DemoData.manyEntries(5000), entry -> row(icon(Icons.FOLDER).tertiary(), text(entry).singleLine()).gap(6))
            .selectable().height(110);

        var tree = tree(DemoData.MODS, DemoData.Mod::children,
            mod -> row(text(mod.name()).singleLine(), spacer(), caption(mod.version())).gap(8))
            .selectable().height(90);

        SampleBuffer frames = new SampleBuffer(160);
        SampleBuffer synthetic = new SampleBuffer(160);
        var charts = grid(
            column(caption("Frame time in this game, ms"),
                lineChart(frames).unit("ms").height(70)
                    .watch(() -> Minecraft.getInstance().getFrameTimeNs(), nanos -> frames.add(nanos / 1e6f))).gap(4),
            column(caption("Synthetic signal (demonstration data)"),
                barChart(synthetic).height(70).colors(value -> value > 0.85f ? 0xFFF0604F : value > 0.7f ? 0xFFF5B23D : 0xCC6DA7EC)
                    .watch(() -> (long) (System.nanoTime() / 50_000_000L),
                        tick -> synthetic.add(DemoData.signal(tick / 20.0, 7)))).gap(4)
        ).columns(Track.flex(1), Track.flex(1)).gap(14);

        var readings = row(
            keyValues().row("Entities", () -> String.valueOf(entities()))
                .row("Position", DataSection::position)
                .row("Memory used", DataSection::memory).width(150),
            column(text("Live readings").role(TextRole.BODY_STRONG),
                caption("Values are read once per frame from the game. Tabular digits keep them steady.")).gap(2).shrink(1)
        ).gap(18).align(Align.START);

        return Blocks.page("Data", "Lists and tables build only the rows in view, so thousands of entries stay smooth.",
            Blocks.group("Sortable table", "Click a column header to sort. Demonstration data.", servers),
            Blocks.group("Five thousand rows", "A virtualized list: scrolling builds rows as they appear.", many),
            Blocks.group("Tree", "Expand with the arrow, or Right and Left on a selected row.", tree),
            Blocks.group("Charts", null, charts),
            Blocks.group("Readings", null, readings));
    }

    private static int entities() {
        var level = Minecraft.getInstance().level;
        return level == null ? 0 : level.getEntityCount();
    }

    private static String position() {
        var player = Minecraft.getInstance().player;
        if (player == null) return "Not in a world";
        return player.getBlockX() + ", " + player.getBlockY() + ", " + player.getBlockZ();
    }

    private static String memory() {
        Runtime runtime = Runtime.getRuntime();
        long used = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
        return used + " MiB";
    }
}
