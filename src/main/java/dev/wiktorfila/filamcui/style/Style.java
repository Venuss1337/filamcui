package dev.wiktorfila.filamcui.style;

import dev.wiktorfila.filamcui.geometry.Insets;
import dev.wiktorfila.filamcui.render.Material;
import dev.wiktorfila.filamcui.text.TextStyle;
import java.util.Objects;

/**
 * The visual properties of a box: its fill, material, border, shadow, corners, content color, font and padding.
 *
 * <p>Every property is optional. An unset property (null) means "inherit from the style underneath" when styles
 * are layered with {@link #merge}. This is what lets you override one property, such as a button's corner
 * radius, without restating the rest.
 *
 * <p>Colors are sRGB ARGB. Lengths are GUI units. A radius of {@link #PILL} rounds the shorter side fully.
 */
public final class Style {
    /** A radius that makes the ends fully round, whatever the element's height. */
    public static final float PILL = Float.POSITIVE_INFINITY;
    public static final Style EMPTY = new Builder().build();

    private final Material.Gradient fill;
    private final Float frost;
    private final Float grain;
    private final Float light;
    private final Float borderWidth;
    private final Integer borderColor;
    private final Material.Shadow shadow;
    private final Float radius;
    private final Integer foreground;
    private final TextStyle font;
    private final Insets padding;
    private final Float opacity;
    private final Float scale;

    private Style(Properties<?> builder) {
        fill = builder.fill;
        frost = builder.frost;
        grain = builder.grain;
        light = builder.light;
        borderWidth = builder.borderWidth;
        borderColor = builder.borderColor;
        shadow = builder.shadow;
        radius = builder.radius;
        foreground = builder.foreground;
        font = builder.font;
        padding = builder.padding;
        opacity = builder.opacity;
        scale = builder.scale;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** A builder pre-filled with this style's properties. */
    public Builder toBuilder() {
        Builder builder = new Builder();
        builder.copy(this);
        return builder;
    }

    /** This style with every property that {@code over} sets replaced by its value. */
    public Style merge(Style over) {
        if (over == null || over == EMPTY) return this;
        if (this == EMPTY) return over;
        Builder merged = toBuilder();
        merged.copy(over);
        return merged.build();
    }

    // Accessors return null when unset. The "or" variants supply a default.

    public Material.Gradient fill() { return fill; }
    public Float frost() { return frost; }
    public Float grain() { return grain; }
    public Float light() { return light; }
    public Float borderWidth() { return borderWidth; }
    public Integer borderColor() { return borderColor; }
    public Material.Shadow shadow() { return shadow; }
    public Float radius() { return radius; }
    public Integer foreground() { return foreground; }
    public TextStyle font() { return font; }
    public Insets padding() { return padding; }
    public Float opacity() { return opacity; }
    public Float scale() { return scale; }

    public int foregroundOr(int fallback) { return foreground != null ? foreground : fallback; }
    public TextStyle fontOr(TextStyle fallback) { return font != null ? font : fallback; }
    public Insets paddingOr(Insets fallback) { return padding != null ? padding : fallback; }
    public float radiusOr(float fallback) { return radius != null ? radius : fallback; }

    /** True when the style draws anything: a visible fill, a border, a shadow or frost. */
    public boolean drawsBox() {
        boolean visibleFill = fill != null && ((fill.start() >>> 24) != 0 || (fill.end() >>> 24) != 0);
        boolean visibleBorder = borderWidth != null && borderWidth > 0 && borderColor != null && (borderColor >>> 24) != 0;
        boolean visibleShadow = shadow != null && shadow.softness() > 0 && (shadow.color() >>> 24) != 0;
        boolean frosted = frost != null && frost > 0;
        return visibleFill || visibleBorder || visibleShadow || frosted;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof Style style)) return false;
        return Objects.equals(fill, style.fill) && Objects.equals(frost, style.frost) && Objects.equals(grain, style.grain)
            && Objects.equals(light, style.light) && Objects.equals(borderWidth, style.borderWidth)
            && Objects.equals(borderColor, style.borderColor) && Objects.equals(shadow, style.shadow)
            && Objects.equals(radius, style.radius) && Objects.equals(foreground, style.foreground)
            && Objects.equals(font, style.font) && Objects.equals(padding, style.padding)
            && Objects.equals(opacity, style.opacity) && Objects.equals(scale, style.scale);
    }

    @Override
    public int hashCode() {
        return Objects.hash(fill, frost, grain, light, borderWidth, borderColor, shadow, radius, foreground, font, padding,
            opacity, scale);
    }

    /**
     * The style properties as fluent setters, shared by {@link Style.Builder} and {@link StyleSet.Builder}.
     * {@code B} is the concrete builder type, so chained calls keep the builder's own methods available.
     */
    public abstract static class Properties<B extends Properties<B>> {
        Material.Gradient fill;
        Float frost;
        Float grain;
        Float light;
        Float borderWidth;
        Integer borderColor;
        Material.Shadow shadow;
        Float radius;
        Integer foreground;
        TextStyle font;
        Insets padding;
        Float opacity;
        Float scale;

        @SuppressWarnings("unchecked")
        private B self() {
            return (B) this;
        }

        /** A solid fill. */
        public B background(int argb) { fill = Material.Gradient.solid(argb); return self(); }

        /** A linear gradient fill. 0 degrees runs left to right, 90 top to bottom. */
        public B background(int startArgb, int endArgb, float degrees) {
            fill = new Material.Gradient(startArgb, endArgb, degrees);
            return self();
        }

        public B background(Material.Gradient gradient) { fill = gradient; return self(); }

        /** How much of the blurred scene shows through, 0 to 1. Only frosted surfaces cost an extra pass. */
        public B frost(float amount) { frost = unit(amount); return self(); }

        /** Film grain, 0 to 1. */
        public B grain(float amount) { grain = unit(amount); return self(); }

        /** A soft key light from above that brightens the upper rim, 0 to 1. */
        public B light(float amount) { light = unit(amount); return self(); }

        public B border(float width, int argb) {
            borderWidth = nonNegative(width);
            borderColor = argb;
            return self();
        }

        public B borderWidth(float width) { borderWidth = nonNegative(width); return self(); }
        public B borderColor(int argb) { borderColor = argb; return self(); }
        public B shadow(Material.Shadow value) { shadow = value; return self(); }
        public B noShadow() { shadow = Material.Shadow.NONE; return self(); }

        /** Uniform corner radius. Use {@link Style#PILL} for fully rounded ends. */
        public B radius(float value) {
            if (!(value >= 0)) throw new IllegalArgumentException("Radius must be non-negative");
            radius = value;
            return self();
        }

        /** Color of text and icons drawn on the box. */
        public B foreground(int argb) { foreground = argb; return self(); }
        public B font(TextStyle value) { font = value; return self(); }
        public B padding(Insets value) { padding = value; return self(); }
        public B padding(float all) { padding = Insets.all(all); return self(); }
        public B padding(float vertical, float horizontal) { padding = Insets.symmetric(vertical, horizontal); return self(); }
        public B opacity(float value) { opacity = unit(value); return self(); }

        /** Visual scale about the element's centre, for press feedback. Does not affect layout. */
        public B scale(float value) {
            if (!(value > 0 && Float.isFinite(value))) throw new IllegalArgumentException("Scale must be positive");
            scale = value;
            return self();
        }

        /** Copies every property {@code style} sets, leaving the others as they are. */
        public B apply(Style style) {
            copy(style);
            return self();
        }

        void copy(Style style) {
            if (style.fill != null) fill = style.fill;
            if (style.frost != null) frost = style.frost;
            if (style.grain != null) grain = style.grain;
            if (style.light != null) light = style.light;
            if (style.borderWidth != null) borderWidth = style.borderWidth;
            if (style.borderColor != null) borderColor = style.borderColor;
            if (style.shadow != null) shadow = style.shadow;
            if (style.radius != null) radius = style.radius;
            if (style.foreground != null) foreground = style.foreground;
            if (style.font != null) font = style.font;
            if (style.padding != null) padding = style.padding;
            if (style.opacity != null) opacity = style.opacity;
            if (style.scale != null) scale = style.scale;
        }

        Style buildStyle() {
            return new Style(this);
        }

        private static float unit(float value) {
            if (!(value >= 0 && value <= 1)) throw new IllegalArgumentException("Expected a value in [0, 1]");
            return value;
        }

        private static float nonNegative(float value) {
            if (!(value >= 0 && Float.isFinite(value))) throw new IllegalArgumentException("Expected a non-negative value");
            return value;
        }
    }

    public static final class Builder extends Properties<Builder> {
        public Style build() {
            return buildStyle();
        }
    }
}
