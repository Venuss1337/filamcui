package dev.wiktorfila.filamcui.style;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * A style for every interaction state: a base {@link Style} plus an optional layer per {@link InteractionState}.
 *
 * <p>{@link #resolve} starts from the base and applies the layer of each active state in the order the states
 * are declared, so later states win. Layers only need the properties that change:
 *
 * <pre>{@code
 * StyleSet button = StyleSet.builder()
 *     .background(0x1FFFFFFF).foreground(0xFFE4ECF5).radius(Style.PILL)
 *     .hovered(s -> s.background(0x2EFFFFFF).foreground(0xFFFFFFFF))
 *     .pressed(s -> s.scale(0.97f))
 *     .disabled(s -> s.opacity(0.45f))
 *     .build();
 * }</pre>
 *
 * <p>Resolved styles are cached per combination of states, so resolving is cheap after the first time.
 */
public final class StyleSet {
    public static final StyleSet EMPTY = new StyleSet(Style.EMPTY, new EnumMap<>(InteractionState.class));

    private final Style base;
    private final EnumMap<InteractionState, Style> layers;
    private final Map<Integer, Style> resolved = new HashMap<>();

    private StyleSet(Style base, EnumMap<InteractionState, Style> layers) {
        this.base = base;
        this.layers = layers;
    }

    public static StyleSet of(Style base) {
        return new StyleSet(base, new EnumMap<>(InteractionState.class));
    }

    public static Builder builder() {
        return new Builder();
    }

    /** A builder pre-filled with this set, for deriving a variant. */
    public Builder toBuilder() {
        Builder builder = new Builder();
        builder.copy(base);
        for (var entry : layers.entrySet()) builder.layer(entry.getKey()).copy(entry.getValue());
        return builder;
    }

    public Style base() {
        return base;
    }

    /** The layer for one state, or {@link Style#EMPTY}. */
    public Style layer(InteractionState state) {
        return layers.getOrDefault(state, Style.EMPTY);
    }

    /** The style for a set of active states, given as {@link InteractionState#bit()} flags. */
    public Style resolve(int states) {
        Style cached = resolved.get(states);
        if (cached != null) return cached;
        Style result = base;
        for (InteractionState state : InteractionState.values()) {
            if (state.in(states)) result = result.merge(layers.get(state));
        }
        resolved.put(states, result);
        return result;
    }

    /** This set with {@code over} layered on top, base onto base and state onto state. */
    public StyleSet merge(StyleSet over) {
        if (over == null || over == EMPTY) return this;
        EnumMap<InteractionState, Style> merged = new EnumMap<>(layers);
        for (var entry : over.layers.entrySet()) {
            merged.merge(entry.getKey(), entry.getValue(), Style::merge);
        }
        return new StyleSet(base.merge(over.base), merged);
    }

    /**
     * Builds a set. The style setters inherited from {@link Style.Properties} set the base; the state methods add
     * layers.
     */
    public static final class Builder extends Style.Properties<Builder> {
        private final EnumMap<InteractionState, Style.Builder> layers = new EnumMap<>(InteractionState.class);

        public Builder hovered(Consumer<Style.Builder> layer) { return layer(InteractionState.HOVERED, layer); }
        public Builder focused(Consumer<Style.Builder> layer) { return layer(InteractionState.FOCUSED, layer); }
        public Builder pressed(Consumer<Style.Builder> layer) { return layer(InteractionState.PRESSED, layer); }
        public Builder selected(Consumer<Style.Builder> layer) { return layer(InteractionState.SELECTED, layer); }
        public Builder checked(Consumer<Style.Builder> layer) { return layer(InteractionState.CHECKED, layer); }
        public Builder error(Consumer<Style.Builder> layer) { return layer(InteractionState.ERROR, layer); }
        public Builder disabled(Consumer<Style.Builder> layer) { return layer(InteractionState.DISABLED, layer); }

        /** Edits the layer of one state, keeping what it already sets. */
        public Builder layer(InteractionState state, Consumer<Style.Builder> edit) {
            edit.accept(layer(state));
            return this;
        }

        Style.Builder layer(InteractionState state) {
            return layers.computeIfAbsent(state, ignored -> new Style.Builder());
        }

        public StyleSet build() {
            EnumMap<InteractionState, Style> built = new EnumMap<>(InteractionState.class);
            for (var entry : layers.entrySet()) built.put(entry.getKey(), entry.getValue().build());
            return new StyleSet(buildStyle(), built);
        }
    }
}
