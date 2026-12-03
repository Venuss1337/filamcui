package dev.wiktorfila.filamcui.state;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Connects a control to a value it does not own: a getter it reads and a setter it calls when the user changes
 * the value.
 *
 * <p>Controls read the getter once per frame while they are shown, so a value changed elsewhere, for example by
 * a command or another screen, appears without any notification code. Getters must therefore be cheap and must
 * not have side effects. The setter runs only on user interaction, on the client thread.
 *
 * <pre>{@code
 * toggle().bind(Binding.of(config::isEnabled, config::setEnabled));
 * slider().bind(Binding.of(volume));   // a State<Float>
 * }</pre>
 */
public interface Binding<T> {
    T get();

    void set(T value);

    static <T> Binding<T> of(Supplier<? extends T> getter, Consumer<? super T> setter) {
        Objects.requireNonNull(getter);
        Objects.requireNonNull(setter);
        return new Binding<>() {
            @Override public T get() { return getter.get(); }
            @Override public void set(T value) { setter.accept(value); }
        };
    }

    static <T> Binding<T> of(State<T> state) {
        Objects.requireNonNull(state);
        return new Binding<>() {
            @Override public T get() { return state.get(); }
            @Override public void set(T value) { state.set(value); }
        };
    }

    /** A binding to a private value, used by controls that own their state. */
    static <T> Binding<T> local(T initial) {
        return of(State.of(initial));
    }
}
