package dev.wiktorfila.filamcui.state;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * A mutable observable value owned by your code.
 *
 * <pre>{@code
 * State<Boolean> notifications = State.of(true);
 * toggle().bind(notifications);              // the toggle shows and changes it
 * notifications.subscribe(config::setNotifications);
 * }</pre>
 *
 * <p>Setting a value equal to the current one, by {@link Object#equals}, does nothing: listeners are not called
 * and the version does not change. Listeners run synchronously inside {@link #set}.
 */
public final class State<T> implements Observable<T> {
    private final Listeners<T> listeners = new Listeners<>();
    private T value;
    private long version;
    private boolean notifying;

    private State(T initial) {
        this.value = initial;
    }

    public static <T> State<T> of(T initial) {
        return new State<>(initial);
    }

    @Override
    public T get() {
        return value;
    }

    @Override
    public long version() {
        return version;
    }

    /** Changes the value and notifies listeners, unless it equals the current value. */
    public void set(T next) {
        if (Objects.equals(value, next)) return;
        if (notifying) {
            // A listener changing the state it listens to would recurse without end in the worst case. Reject
            // it with a clear message rather than a stack overflow.
            throw new IllegalStateException("A State listener tried to change the same State during notification");
        }
        value = next;
        version++;
        notifying = true;
        try {
            listeners.notify(next);
        } finally {
            notifying = false;
        }
    }

    /** Replaces the value with a function of the current value. */
    public void update(UnaryOperator<T> change) {
        set(change.apply(value));
    }

    @Override
    public Subscription subscribe(Consumer<? super T> listener) {
        return listeners.add(Objects.requireNonNull(listener));
    }

    /** The number of active subscriptions. Useful in tests that check for leaks. */
    public int subscriberCount() {
        return listeners.size();
    }

    @Override
    public String toString() {
        return "State[" + value + "]";
    }
}
