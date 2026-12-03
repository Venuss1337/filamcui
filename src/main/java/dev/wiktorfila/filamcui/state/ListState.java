package dev.wiktorfila.filamcui.state;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * An observable list, for interface content that changes over time: rows received from the network, search
 * results or log entries. List elements such as {@code Ui.each} rebuild only the rows whose keys changed.
 *
 * <p>Every mutation increases the version once and notifies listeners once with the current contents, so a batch
 * change with {@link #setAll} costs one update.
 */
public final class ListState<T> implements Observable<List<T>> {
    private final ArrayList<T> items;
    private final List<T> view;
    private final Listeners<List<T>> listeners = new Listeners<>();
    private long version;

    private ListState(Collection<? extends T> initial) {
        items = new ArrayList<>(initial);
        view = Collections.unmodifiableList(items);
    }

    public static <T> ListState<T> of() {
        return new ListState<>(List.of());
    }

    public static <T> ListState<T> of(Collection<? extends T> initial) {
        return new ListState<>(initial);
    }

    /** A read-only view of the current contents. It changes as the list changes. */
    @Override
    public List<T> get() {
        return view;
    }

    @Override
    public long version() {
        return version;
    }

    @Override
    public Subscription subscribe(Consumer<? super List<T>> listener) {
        return listeners.add(Objects.requireNonNull(listener));
    }

    public int size() {
        return items.size();
    }

    public T get(int index) {
        return items.get(index);
    }

    public void add(T item) {
        items.add(item);
        changed();
    }

    public void add(int index, T item) {
        items.add(index, item);
        changed();
    }

    public void set(int index, T item) {
        if (Objects.equals(items.get(index), item)) return;
        items.set(index, item);
        changed();
    }

    public T remove(int index) {
        T removed = items.remove(index);
        changed();
        return removed;
    }

    public boolean remove(T item) {
        boolean removed = items.remove(item);
        if (removed) changed();
        return removed;
    }

    public boolean removeIf(Predicate<? super T> filter) {
        boolean removed = items.removeIf(filter);
        if (removed) changed();
        return removed;
    }

    public void clear() {
        if (items.isEmpty()) return;
        items.clear();
        changed();
    }

    /** Replaces all contents in one change. Does nothing when the new contents are equal. */
    public void setAll(Collection<? extends T> contents) {
        if (items.size() == contents.size() && items.equals(new ArrayList<>(contents))) return;
        items.clear();
        items.addAll(contents);
        changed();
    }

    private void changed() {
        version++;
        listeners.notify(view);
    }
}
