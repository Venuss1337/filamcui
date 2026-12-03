package dev.wiktorfila.filamcui.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class StateTest {
    @Test
    void equalValuesDoNotNotifyOrChangeTheVersion() {
        State<String> state = State.of("a");
        List<String> seen = new ArrayList<>();
        Subscription subscription = state.subscribe(seen::add);
        state.set("a");
        state.set("b");
        state.update(value -> value + "c");
        assertEquals(List.of("b", "bc"), seen);
        assertEquals(2, state.version());
        subscription.close();
        subscription.close();
        state.set("d");
        assertEquals(2, seen.size());
        assertEquals(0, state.subscriberCount());
    }

    @Test
    void listenersMayUnsubscribeDuringNotification() {
        State<Integer> state = State.of(0);
        List<Integer> seen = new ArrayList<>();
        Subscription[] second = new Subscription[1];
        state.subscribe(value -> second[0].close());
        second[0] = state.subscribe(seen::add);
        state.set(1);
        assertEquals(List.of(), seen);
    }

    @Test
    void changingTheSameStateFromItsListenerIsRejected() {
        State<Integer> state = State.of(0);
        state.subscribe(value -> state.set(value + 1));
        assertThrows(IllegalStateException.class, () -> state.set(1));
    }

    @Test
    void derivedValuesRecomputeLazilyAndReleaseTheirSources() {
        State<Integer> count = State.of(2);
        int[] computations = {0};
        Observable<String> label = count.map(value -> {
            computations[0]++;
            return value + " players";
        });
        assertEquals("2 players", label.get());
        assertEquals("2 players", label.get());
        assertEquals(1, computations[0]);

        List<String> seen = new ArrayList<>();
        Subscription subscription = label.subscribe(seen::add);
        assertEquals(1, count.subscriberCount());
        count.set(3);
        assertEquals(List.of("3 players"), seen);
        subscription.close();
        assertEquals(0, count.subscriberCount());
    }

    @Test
    void combinedValuesFollowBothSources() {
        State<Integer> online = State.of(3);
        State<Integer> capacity = State.of(20);
        Observable<String> text = Observable.combine(online, capacity, (a, b) -> a + "/" + b);
        long before = text.version();
        capacity.set(30);
        assertEquals("3/30", text.get());
        assertEquals(before + 1, text.version());
    }

    @Test
    void listStateNotifiesOncePerChange() {
        ListState<String> rows = ListState.of();
        List<Integer> sizes = new ArrayList<>();
        rows.subscribe(list -> sizes.add(list.size()));
        rows.add("a");
        rows.setAll(List.of("x", "y", "z"));
        rows.setAll(List.of("x", "y", "z"));
        rows.removeIf(value -> value.equals("y"));
        rows.clear();
        rows.clear();
        assertEquals(List.of(1, 3, 2, 0), sizes);
        assertEquals(4, rows.version());
    }

    @Test
    void bindingsReadAndWriteThroughAccessors() {
        boolean[] enabled = {false};
        Binding<Boolean> binding = Binding.of(() -> enabled[0], value -> enabled[0] = value);
        binding.set(true);
        assertEquals(true, binding.get());
        assertEquals(true, enabled[0]);
    }
}
