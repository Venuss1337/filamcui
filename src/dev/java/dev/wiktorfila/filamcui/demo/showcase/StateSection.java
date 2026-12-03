package dev.wiktorfila.filamcui.demo.showcase;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.ButtonVariant;
import dev.wiktorfila.filamcui.components.Flex;
import dev.wiktorfila.filamcui.components.Stack;
import dev.wiktorfila.filamcui.components.Text;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.state.ListState;
import dev.wiktorfila.filamcui.state.Observable;
import dev.wiktorfila.filamcui.state.State;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icons;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Observable state, derived values, bindings to plain objects, keyed lists and asynchronous results. */
final class StateSection {
    private StateSection() {}

    /** An ordinary settings object with getters and setters, as a mod's config usually is. */
    static final class Config {
        private boolean particles = true;
        private float brightness = 0.6f;

        boolean particles() { return particles; }
        void setParticles(boolean value) { particles = value; }
        float brightness() { return brightness; }
        void setBrightness(float value) { brightness = value; }

        String describe() {
            return "Object now: particles " + (particles ? "on" : "off") + ", brightness " + Math.round(brightness * 100) + "%";
        }
    }

    private static final Config CONFIG = new Config();
    private static int nextPlayer = 4;

    static Element<?> build() {
        return Blocks.page("State", "Bind controls to your own state; the interface follows changes made anywhere.",
            Blocks.group("Observable values", null, counter()),
            Blocks.group("Plain objects", "Bindings read the getter once per frame, so changes from commands or other "
                + "screens appear by themselves.", plainObject()),
            Blocks.group("Keyed lists", "Each item keeps its element while the list changes around it.", roster()),
            Blocks.group("Asynchronous results", "The work runs on another thread; the result is built into the "
                + "interface on the client thread.", asyncResult()));
    }

    private static Element<?> counter() {
        State<Integer> count = State.of(3);
        Observable<String> summary = count.map(value -> value == 1 ? "1 waypoint" : value + " waypoints");
        return row(
            iconButton(Icons.MINUS).label("Remove").onClick(() -> count.update(value -> Math.max(0, value - 1))),
            text(count).role(TextRole.HEADLINE).width(36).center(),
            iconButton(Icons.PLUS).label("Add").onClick(() -> count.update(value -> value + 1)),
            column(text(summary).role(TextRole.BODY_STRONG),
                caption("A derived value, recomputed only when the count changes")).gap(2).margin(0, 0, 0, 8).shrink(1)
        ).gap(6).align(Align.CENTER);
    }

    private static Element<?> plainObject() {
        return column(
            Blocks.setting("Particles", "Bound to a getter and setter on a plain object",
                toggle().bind(CONFIG::particles, CONFIG::setParticles)),
            row(caption("Brightness"),
                slider(0, 1).bind(CONFIG::brightness, CONFIG::setBrightness).format(value -> Math.round(value * 100) + "%").grow(1)).gap(8),
            // Live text reads the object once per frame and repaints only when the description changes.
            text(CONFIG::describe).role(TextRole.CAPTION).tertiary()
        ).gap(8);
    }

    private static Element<?> roster() {
        ListState<String> players = ListState.of(List.of("Alex", "Steve", "Kai"));
        Flex controls = row(
            button("Player joins").leadingIcon(Icons.PLUS).onClick(() -> players.add("Player " + nextPlayer++)),
            button("Last leaves").variant(ButtonVariant.GHOST).onClick(() -> {
                if (players.size() > 0) players.remove(players.size() - 1);
            }),
            spacer(),
            text(() -> players.size() + " online").role(TextRole.CAPTION_STRONG)
        ).gap(6).align(Align.CENTER);
        return column(controls,
            each(players, name -> name, name -> row(avatar(name).diameter(12), text(name), spacer(), caption("Joined just now")).gap(6)).gap(4)
        ).gap(8);
    }

    private static Element<?> asyncResult() {
        Stack result = stack().minHeight(40);
        Text placeholder = caption("Nothing loaded yet.");
        result.add(placeholder);
        var load = button("Load worlds").leadingIcon(Icons.DOWNLOAD).onClick(() -> {
            // A future that completes on another thread after a delay, standing in for disk or network work.
            CompletableFuture<List<String>> worlds = CompletableFuture.supplyAsync(
                () -> List.of("Lantern Valley", "Creative test", "Speedrun 3"),
                CompletableFuture.delayedExecutor(1200, TimeUnit.MILLISECONDS));
            result.clear();
            result.add(async(worlds, names -> {
                Flex list = column().gap(4);
                for (String name : names) list.add(row(icon(Icons.GLOBE).tertiary(), text(name)).gap(6));
                return list;
            }));
        });
        return column(load, result).gap(8).align(Align.START);
    }
}
