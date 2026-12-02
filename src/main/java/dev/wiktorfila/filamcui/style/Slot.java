package dev.wiktorfila.filamcui.style;

import java.util.Objects;

/**
 * The name of a styleable part of a component family, such as the track of every switch. A theme supplies a
 * {@link StyleSet} for every slot; see {@link Slots} for the built-in ones.
 *
 * <p>Custom components can define their own slots. When a theme has no style for a slot, it falls back to the
 * slot's default, which is computed from the theme's tokens, so custom slots follow theme changes too.
 */
public final class Slot {
    /** Computes a slot's default style from a theme's tokens. */
    @FunctionalInterface
    public interface DefaultStyle {
        StyleSet create(Theme theme);
    }

    private final String name;
    private final DefaultStyle defaultStyle;

    private Slot(String name, DefaultStyle defaultStyle) {
        this.name = Objects.requireNonNull(name);
        this.defaultStyle = Objects.requireNonNull(defaultStyle);
    }

    /** A slot whose default is derived from the theme. {@code name} is for debugging and error messages. */
    public static Slot of(String name, DefaultStyle defaultStyle) {
        return new Slot(name, defaultStyle);
    }

    public String name() {
        return name;
    }

    StyleSet createDefault(Theme theme) {
        return defaultStyle.create(theme);
    }

    @Override
    public String toString() {
        return "Slot[" + name + "]";
    }
}
