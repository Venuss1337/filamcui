package dev.wiktorfila.filamcui.demo.docs;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.Flex;
import dev.wiktorfila.filamcui.state.ListState;
import dev.wiktorfila.filamcui.state.Observable;
import dev.wiktorfila.filamcui.state.State;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icons;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;

/** docs/state.md */
final class StateExamples {
    private StateExamples() {}

    // state: local state
    static Flex counter() {
        State<Integer> count = State.of(0);
        return row(
            iconButton(Icons.MINUS).onClick(() -> count.update(value -> value - 1)),
            text(count).role(TextRole.HEADLINE),
            iconButton(Icons.PLUS).onClick(() -> count.update(value -> value + 1))
        ).gap(8);
    }

    // state: derived values
    static Flex summary(State<Integer> players, State<Integer> capacity) {
        Observable<String> label = Observable.combine(players, capacity, (online, max) -> online + " of " + max + " online");
        Observable<Boolean> full = Observable.combine(players, capacity, (online, max) -> online >= max);
        return row(text(label), badge("Full").visible(full)).gap(6);
    }

    // state: mapped values
    static Observable<Integer> total(ListState<Integer> scores) {
        return scores.map(list -> list.stream().mapToInt(Integer::intValue).sum());
    }

    // state: external objects
    static final class Options {
        private boolean autosave = true;
        boolean autosave() { return autosave; }
        void setAutosave(boolean value) { autosave = value; }
    }

    static Element<?> autosaveToggle(Options options) {
        return toggle().bind(options::autosave, options::setAutosave);
    }

    // state: reading the game
    static Element<?> health() {
        return text(() -> {
            var player = Minecraft.getInstance().player;
            return player == null ? "–" : Math.round(player.getHealth()) + " ♥";
        });
    }

    // state: watch
    static Element<?> latency(State<Integer> ping) {
        var bar = progress(0f);
        return bar.watch(ping, value -> bar.progress(Math.min(1f, value / 300f)));
    }

    // state: lists
    static Element<?> roster(ListState<String> players) {
        return column(
            button("Add player").onClick(() -> players.add("Player " + (players.size() + 1))),
            each(players, name -> name, name -> row(avatar(name), text(name).grow(1),
                iconButton(Icons.CLOSE).onClick(() -> players.remove(name))).gap(6))
        ).gap(6);
    }

    // state: asynchronous results
    static Element<?> worlds() {
        CompletableFuture<List<String>> load = CompletableFuture.supplyAsync(() -> List.of("Lantern Valley", "Copper Coast"));
        return async(load, names -> list(names, name -> text(name)).height(80));
    }
}
