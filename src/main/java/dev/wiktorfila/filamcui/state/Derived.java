package dev.wiktorfila.filamcui.state;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Consumer;

/**
 * A read-only value computed from one or two sources.
 *
 * <p>It recomputes lazily: {@link #get} compares the sources' versions with the ones used for the cached value
 * and recomputes only when they differ. While someone subscribes to it, it subscribes to its sources and
 * forwards changes. When the last subscriber leaves, it unsubscribes, so an unused derived value never keeps its
 * sources' listener lists growing.
 */
final class Derived<A, B, R> implements Observable<R> {
    private final Observable<A> first;
    private final Observable<B> second;
    private final BiFunction<? super A, ? super B, ? extends R> computation;
    private final Listeners<R> listeners = new Listeners<>();
    private Subscription firstSubscription = Subscription.NONE;
    private Subscription secondSubscription = Subscription.NONE;
    private long firstVersion = -1;
    private long secondVersion = -1;
    private long version;
    private R cached;

    Derived(Observable<A> first, Observable<B> second, BiFunction<? super A, ? super B, ? extends R> computation) {
        this.first = Objects.requireNonNull(first);
        this.second = second;
        this.computation = computation;
    }

    @Override
    public R get() {
        long currentFirst = first.version();
        long currentSecond = second == null ? 0 : second.version();
        if (currentFirst != firstVersion || currentSecond != secondVersion) {
            R next = computation.apply(first.get(), second == null ? null : second.get());
            boolean initial = firstVersion < 0;
            firstVersion = currentFirst;
            secondVersion = currentSecond;
            if (initial || !Objects.equals(next, cached)) {
                if (!initial) version++;
                cached = next;
            }
        }
        return cached;
    }

    @Override
    public long version() {
        // Reading the value brings the version up to date with the sources.
        get();
        return version;
    }

    @Override
    public Subscription subscribe(Consumer<? super R> listener) {
        Objects.requireNonNull(listener);
        if (listeners.isEmpty()) {
            get();
            firstSubscription = first.subscribe(ignored -> sourceChanged());
            if (second != null) secondSubscription = second.subscribe(ignored -> sourceChanged());
        }
        Subscription subscription = listeners.add(listener);
        return () -> {
            subscription.close();
            if (listeners.isEmpty()) {
                firstSubscription.close();
                secondSubscription.close();
                firstSubscription = Subscription.NONE;
                secondSubscription = Subscription.NONE;
            }
        };
    }

    private void sourceChanged() {
        long before = version;
        R value = get();
        if (version != before) listeners.notify(value);
    }
}
