package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.state.Binding;
import dev.wiktorfila.filamcui.state.State;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The value handling shared by every control that edits a value: switches, checkboxes, sliders, text fields,
 * selects and so on.
 *
 * <h2>Who owns the value</h2>
 * <ul>
 *   <li>By default the control owns it. {@link #value(Object)} sets it; {@link #onChange} reports user changes.</li>
 *   <li>{@link #bind(State)} or {@link #bind(Supplier, Consumer)} make your code the owner. The control shows the
 *   bound value, reading it once per frame, and writes user changes back through the setter. Changes made
 *   elsewhere, for example by a command, appear on the next frame.</li>
 * </ul>
 *
 * <p>{@link #onChange} runs after a user change has been written, on the client thread. It never runs for changes
 * that came from your own code.
 */
public abstract class ValueControl<T, S extends ValueControl<T, S>> extends Container<S> {
    private Binding<T> binding;
    private Consumer<? super T> changeListener;
    private T shown;
    private boolean hasShown;

    protected ValueControl(T initial) {
        binding = Binding.local(initial);
        setWantsFrames(true);
    }

    /** Sets the value. Replaces any binding with a value owned by this control. */
    public S value(T value) {
        binding = Binding.local(value);
        sync();
        return self();
    }

    /** Shows and edits a {@link State}. */
    public S bind(State<T> state) {
        return bind(Binding.of(state));
    }

    /** Shows the getter's value and writes user changes through the setter. */
    public S bind(Supplier<? extends T> getter, Consumer<? super T> setter) {
        return bind(Binding.of(getter, setter));
    }

    public S bind(Binding<T> value) {
        binding = Objects.requireNonNull(value);
        sync();
        return self();
    }

    /** Runs after the user changes the value. */
    public S onChange(Consumer<? super T> listener) {
        changeListener = listener;
        return self();
    }

    /** The current value. */
    public T value() {
        return binding.get();
    }

    /**
     * Applies a change made by the user: writes it through the binding, updates the display and notifies the
     * listener. Subclasses call this from their input handling.
     */
    protected void commit(T next) {
        if (Objects.equals(next, binding.get())) return;
        binding.set(next);
        sync();
        if (changeListener != null) changeListener.accept(next);
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        sync();
    }

    private void sync() {
        T current = binding.get();
        if (!hasShown || !Objects.equals(current, shown)) {
            boolean first = !hasShown;
            shown = current;
            hasShown = true;
            valueShown(current, first);
        }
    }

    /**
     * Called when the displayed value changes, from user input or from the bound value. {@code first} is true the
     * first time, when the control should show the value without animating.
     */
    protected abstract void valueShown(T value, boolean first);

    @Override
    protected boolean defaultFocusable() {
        return true;
    }

    protected static void requireFinite(float value) {
        if (!Float.isFinite(value)) throw new IllegalArgumentException("Value must be finite");
    }
}
