package dev.wiktorfila.filamcui.style;

import dev.wiktorfila.filamcui.text.TextStyle;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * A complete visual identity: design tokens plus the styles of every component part.
 *
 * <h2>Tokens</h2>
 * {@link ColorScheme} colors, {@link Typography}, {@link Spacing}, {@link Shape}, {@link Sizes},
 * {@link Surfaces} and {@link MotionTokens}. Component styles are computed from tokens, so changing the accent
 * color or the corner radii restyles every component.
 *
 * <h2>Style precedence</h2>
 * From weakest to strongest:
 * <ol>
 *   <li>The slot's default, computed from this theme's tokens.</li>
 *   <li>This theme's edits of that slot, from {@link Builder#style}, applied in the order they were added, or a
 *   replacement from {@link Builder#replaceStyle}.</li>
 *   <li>The component variant, which chooses which slot is used, for example a primary or a ghost button.</li>
 *   <li>Per-instance overrides from the element's {@code style(...)} method.</li>
 *   <li>Within the result, the layers of the active interaction states, in {@link InteractionState} order.</li>
 * </ol>
 *
 * <h2>Using themes</h2>
 * Themes are immutable, so any number of interfaces can use different themes at once, and a subtree can use
 * another theme with {@code element.theme(...)}. Derive variations with {@link #toBuilder()}:
 *
 * <pre>{@code
 * Theme mine = Themes.FILA.toBuilder()
 *     .name("Emerald")
 *     .accent(0xFF4CC38A)
 *     .style(Slots.BUTTON_PRIMARY, s -> s.radius(4))
 *     .build();
 * }</pre>
 *
 * <p>Resolved styles are cached inside the theme. Use themes on the client thread.
 */
public final class Theme {
    private final String name;
    private final boolean dark;
    private final ColorScheme colors;
    private final Typography typography;
    private final Spacing spacing;
    private final Shape shape;
    private final Sizes sizes;
    private final Surfaces surfaces;
    private final MotionTokens motion;
    private final boolean interactionSounds;
    private final Map<Slot, UnaryOperator<StyleSet>> slotEdits;
    private final Map<Slot, StyleSet> resolvedSlots = new HashMap<>();

    private Theme(Builder builder) {
        name = builder.name;
        dark = builder.dark;
        colors = Objects.requireNonNull(builder.colors, "colors");
        typography = Objects.requireNonNull(builder.typography, "typography");
        spacing = builder.spacing;
        shape = builder.shape;
        sizes = builder.sizes;
        surfaces = builder.surfaces;
        motion = builder.motion;
        interactionSounds = builder.interactionSounds;
        slotEdits = new LinkedHashMap<>(builder.slotEdits);
    }

    public static Builder builder() {
        return new Builder();
    }

    public Builder toBuilder() {
        Builder builder = new Builder();
        builder.name = name;
        builder.dark = dark;
        builder.colors = colors;
        builder.typography = typography;
        builder.spacing = spacing;
        builder.shape = shape;
        builder.sizes = sizes;
        builder.surfaces = surfaces;
        builder.motion = motion;
        builder.interactionSounds = interactionSounds;
        builder.slotEdits.putAll(slotEdits);
        return builder;
    }

    public String name() { return name; }

    /** True for themes with light content on dark surfaces. Components use it for a few contrast decisions. */
    public boolean dark() { return dark; }
    public ColorScheme colors() { return colors; }
    public Typography typography() { return typography; }
    public Spacing spacing() { return spacing; }
    public Shape shape() { return shape; }
    public Sizes sizes() { return sizes; }
    public Surfaces surfaces() { return surfaces; }
    public MotionTokens motion() { return motion; }

    /** True when controls play Minecraft's button click sound when activated. */
    public boolean interactionSounds() { return interactionSounds; }

    /** The font for a text role. */
    public TextStyle font(TextRole role) {
        return typography.get(role);
    }

    /** The style of a slot, with this theme's edits applied. */
    public StyleSet style(Slot slot) {
        StyleSet cached = resolvedSlots.get(slot);
        if (cached != null) return cached;
        StyleSet resolved = slot.createDefault(this);
        UnaryOperator<StyleSet> edit = slotEdits.get(slot);
        if (edit != null) resolved = edit.apply(resolved);
        resolvedSlots.put(slot, resolved);
        return resolved;
    }

    @Override
    public String toString() {
        return "Theme[" + name + "]";
    }

    public static final class Builder {
        private String name = "Custom";
        private boolean dark = true;
        private ColorScheme colors;
        private Typography typography = Typography.inter(1);
        private Spacing spacing = Spacing.DEFAULT;
        private Shape shape = Shape.SOFT;
        private Sizes sizes = Sizes.DEFAULT;
        private Surfaces surfaces = Surfaces.GLASS;
        private MotionTokens motion = MotionTokens.DEFAULT;
        private boolean interactionSounds;
        private final Map<Slot, UnaryOperator<StyleSet>> slotEdits = new LinkedHashMap<>();

        public Builder name(String value) { name = Objects.requireNonNull(value); return this; }
        public Builder dark(boolean value) { dark = value; return this; }
        public Builder colors(ColorScheme value) { colors = Objects.requireNonNull(value); return this; }

        /** Edits the current colors. */
        public Builder colors(Consumer<ColorScheme.Builder> edit) {
            ColorScheme.Builder builder = colors.toBuilder();
            edit.accept(builder);
            colors = builder.build();
            return this;
        }

        /** Changes the accent color and its derived roles across every component. */
        public Builder accent(int argb) {
            return colors(builder -> builder.accent(argb));
        }

        public Builder typography(Typography value) { typography = Objects.requireNonNull(value); return this; }
        public Builder spacing(Spacing value) { spacing = Objects.requireNonNull(value); return this; }
        public Builder shape(Shape value) { shape = Objects.requireNonNull(value); return this; }
        public Builder sizes(Sizes value) { sizes = Objects.requireNonNull(value); return this; }
        public Builder surfaces(Surfaces value) { surfaces = Objects.requireNonNull(value); return this; }

        /** Shortcut for changing only the panel treatment: frosted, clear or solid. */
        public Builder treatment(Surfaces.Treatment value) { surfaces = surfaces.withTreatment(value); return this; }
        public Builder motion(MotionTokens value) { motion = Objects.requireNonNull(value); return this; }
        public Builder interactionSounds(boolean value) { interactionSounds = value; return this; }

        /**
         * Edits a slot's style. The edit sees the style as it is so far, the default plus earlier edits, and only
         * needs to set what changes.
         */
        public Builder style(Slot slot, Consumer<StyleSet.Builder> edit) {
            Objects.requireNonNull(edit);
            UnaryOperator<StyleSet> previous = slotEdits.get(slot);
            slotEdits.put(slot, current -> {
                StyleSet base = previous != null ? previous.apply(current) : current;
                StyleSet.Builder builder = base.toBuilder();
                edit.accept(builder);
                return builder.build();
            });
            return this;
        }

        /** Replaces a slot's style entirely, ignoring its default. */
        public Builder replaceStyle(Slot slot, StyleSet replacement) {
            Objects.requireNonNull(replacement);
            slotEdits.put(slot, ignored -> replacement);
            return this;
        }

        public Theme build() {
            return new Theme(this);
        }
    }
}
