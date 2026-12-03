package dev.wiktorfila.filamcui.state;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * A value that can change and tells listeners when it does.
 *
 * <p>Two ways to follow changes:
 * <ul>
 *   <li>{@link #subscribe}: a listener runs right after each change. Use it to react, for example to save a
 *   setting. Close the returned subscription when you no longer need it.</li>
 *   <li>{@link #version}: a number that increases on every change. Interface elements compare it once per frame,
 *   which needs no subscription and so cannot leak.</li>
 * </ul>
 *
 * <p>Observables are not thread-safe. Read and change them on the Minecraft client thread. To deliver a result
 * from another thread, schedule the change with {@code Minecraft.getInstance().execute(...)}.
 */
public interface Observable<T> {
    T get();

    /** Increases whenever the value changes. Starts at zero. */
    long version();

    /** Calls {@code listener} with the new value after every change. Does not call it for the current value. */
    Subscription subscribe(Consumer<? super T> listener);

    /**
     * A read-only view that transforms this value. The mapping runs lazily, only when the result is read after
     * a change, so expensive mappings cost nothing while nobody looks.
     */
    default <R> Observable<R> map(Function<? super T, ? extends R> mapping) {
        Objects.requireNonNull(mapping);
        return new Derived<>(this, null, (first, ignored) -> mapping.apply(first));
    }

    /** A read-only value computed from two observables, recomputed lazily when either changes. */
    static <A, B, R> Observable<R> combine(Observable<A> first, Observable<B> second,
                                           BiFunction<? super A, ? super B, ? extends R> combination) {
        Objects.requireNonNull(combination);
        return new Derived<>(first, second, combination);
    }

    /** A value that never changes. Useful where an API expects an observable. */
    static <T> Observable<T> constant(T value) {
        return new Observable<>() {
            @Override public T get() { return value; }
            @Override public long version() { return 0; }
            @Override public Subscription subscribe(Consumer<? super T> listener) { return Subscription.NONE; }
        };
    }
}
