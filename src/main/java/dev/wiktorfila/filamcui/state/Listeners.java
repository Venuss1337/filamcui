package dev.wiktorfila.filamcui.state;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The listener list shared by the observable types. Listeners may subscribe or unsubscribe while a notification
 * is running: the notification works on a snapshot, and a listener removed during it is not called afterwards.
 */
final class Listeners<T> {
    private final List<Entry<T>> entries = new ArrayList<>(2);

    private static final class Entry<T> {
        final Consumer<? super T> listener;
        boolean active = true;

        Entry(Consumer<? super T> listener) {
            this.listener = listener;
        }
    }

    Subscription add(Consumer<? super T> listener) {
        Entry<T> entry = new Entry<>(listener);
        entries.add(entry);
        return () -> {
            entry.active = false;
            entries.remove(entry);
        };
    }

    boolean isEmpty() {
        return entries.isEmpty();
    }

    int size() {
        return entries.size();
    }

    void notify(T value) {
        if (entries.isEmpty()) return;
        // A snapshot keeps the iteration safe when listeners change the list.
        List<Entry<T>> snapshot = List.copyOf(entries);
        for (Entry<T> entry : snapshot) {
            if (entry.active) entry.listener.accept(value);
        }
    }
}
