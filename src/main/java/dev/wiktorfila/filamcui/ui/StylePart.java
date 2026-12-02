package dev.wiktorfila.filamcui.ui;

import dev.wiktorfila.filamcui.animation.AnimatedColor;
import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.MotionContext;
import dev.wiktorfila.filamcui.animation.MotionSpec;
import dev.wiktorfila.filamcui.geometry.Corners;
import dev.wiktorfila.filamcui.geometry.Insets;
import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.render.Material;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Style;
import dev.wiktorfila.filamcui.style.StyleSet;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.text.TextStyle;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * One styled part of a component: its theme slot, its per-instance overrides, and the animation between the
 * styles of different interaction states.
 *
 * <p>Every element has a main part, which {@code element.style(...)} edits. Components with several visible parts,
 * such as a switch's track and thumb, keep one {@code StylePart} for each and expose an edit method for each.
 * Custom components use parts the same way:
 *
 * <pre>{@code
 * private final StylePart needle = new StylePart(MY_NEEDLE_SLOT);
 *
 * protected void paint(PaintContext context) {
 *     needle.update(context, context.states());
 *     needle.paintBox(context, needleRect);
 * }
 * }</pre>
 *
 * <h2>Animation</h2>
 * When the resolved style changes, for example on hover, every numeric property and color glides to its new
 * value on the theme's quick spring: fill, border, foreground, shadow, frost, grain, light, radius, opacity and
 * scale. Font and padding change immediately, because they change layout. Under reduced motion every property
 * changes immediately. The {@link Material} handed to the renderer is rebuilt only while something moves.
 */
public final class StylePart {
    private Slot slot;
    private StyleSet override = StyleSet.EMPTY;
    private Theme mergedFor;
    private StyleSet merged;

    private Style target;
    private boolean initialized;
    private final AnimatedColor fillStart = new AnimatedColor(0, MotionSpec.INSTANT);
    private final AnimatedColor fillEnd = new AnimatedColor(0, MotionSpec.INSTANT);
    private final AnimatedColor borderColor = new AnimatedColor(0, MotionSpec.INSTANT);
    private final AnimatedColor foreground = new AnimatedColor(0, MotionSpec.INSTANT);
    private final AnimatedColor shadowColor = new AnimatedColor(0, MotionSpec.INSTANT);
    private final AnimatedFloat borderWidth = new AnimatedFloat(0, MotionSpec.INSTANT);
    private final AnimatedFloat frost = new AnimatedFloat(0, MotionSpec.INSTANT);
    private final AnimatedFloat grain = new AnimatedFloat(0, MotionSpec.INSTANT);
    private final AnimatedFloat light = new AnimatedFloat(0, MotionSpec.INSTANT);
    private final AnimatedFloat radius = new AnimatedFloat(0, MotionSpec.INSTANT);
    private final AnimatedFloat opacity = new AnimatedFloat(1, MotionSpec.INSTANT);
    private final AnimatedFloat scale = new AnimatedFloat(1, MotionSpec.INSTANT);
    private final AnimatedFloat shadowSoftness = new AnimatedFloat(0, MotionSpec.INSTANT);
    private final AnimatedFloat shadowX = new AnimatedFloat(0, MotionSpec.INSTANT);
    private final AnimatedFloat shadowY = new AnimatedFloat(0, MotionSpec.INSTANT);
    private float gradientAngle;
    private boolean pill;

    // The material is cached while nothing animates. Corners are cached per size.
    private Material material;
    private boolean materialStale = true;
    private Corners corners;
    private float cornersWidth = -1;
    private float cornersHeight = -1;
    private float cornersRadius = -1;

    /** A part styled by {@code slot}, or only by overrides when {@code slot} is null. */
    public StylePart(Slot slot) {
        this.slot = slot;
    }

    public Slot slot() {
        return slot;
    }

    /** Switches to another slot, for example when a button's variant changes. Its look animates to the new style. */
    public void setSlot(Slot next) {
        if (Objects.equals(slot, next)) return;
        slot = next;
        mergedFor = null;
    }

    /** Replaces the per-instance overrides. */
    public void setOverride(StyleSet next) {
        override = next == null ? StyleSet.EMPTY : next;
        mergedFor = null;
    }

    /** Adds to the per-instance overrides. Later edits win over earlier ones. */
    public void editOverride(Consumer<StyleSet.Builder> edit) {
        StyleSet.Builder builder = StyleSet.builder();
        edit.accept(builder);
        setOverride(override.merge(builder.build()));
    }

    /** True when neither a slot nor overrides style this part: it draws nothing. */
    public boolean isUnstyled() {
        return slot == null && override == StyleSet.EMPTY;
    }

    /** The theme's style for the slot with the overrides layered on top. Cached per theme. */
    public StyleSet styleSet(Theme theme) {
        if (mergedFor != theme) {
            StyleSet themed = slot != null ? theme.style(slot) : StyleSet.EMPTY;
            merged = themed.merge(override);
            mergedFor = theme;
        }
        return merged;
    }

    /** The style for the given states, without animation. */
    public Style resolve(Theme theme, int states) {
        return styleSet(theme).resolve(states);
    }

    /**
     * Resolves the style for the states and retargets the animated values. Call once per frame before painting.
     * Returns the resolved (target) style.
     */
    public Style update(Theme theme, int states, MotionContext motion) {
        Style resolved = resolve(theme, states);
        if (resolved != target) retarget(resolved, theme.motion().quick(), motion);
        if (isAnimating()) materialStale = true;
        return resolved;
    }

    /** Convenience for painting code: uses the context's theme and clock. */
    public Style update(PaintContext context, int states) {
        return update(context.theme(), states, context);
    }

    public Style target() {
        return target == null ? Style.EMPTY : target;
    }

    private void retarget(Style next, MotionSpec spec, MotionContext motion) {
        Style previous = target;
        target = next;
        materialStale = true;
        Material.Gradient fill = next.fill();
        int start = fill != null ? fill.start() : 0;
        int end = fill != null ? fill.end() : 0;
        gradientAngle = fill != null ? fill.degrees() : 0;
        Material.Shadow shadow = next.shadow() != null ? next.shadow() : Material.Shadow.NONE;
        boolean nextPill = next.radius() != null && next.radius() == Style.PILL;

        if (!initialized) {
            // The first style appears as it is. Animating from transparent would make every screen fade in twice.
            initialized = true;
            fillStart.snapTo(start);
            fillEnd.snapTo(end);
            borderColor.snapTo(next.borderColor() != null ? next.borderColor() : 0);
            foreground.snapTo(next.foreground() != null ? next.foreground() : 0);
            shadowColor.snapTo(shadow.color());
            borderWidth.snapTo(next.borderWidth() != null ? next.borderWidth() : 0);
            frost.snapTo(orZero(next.frost()));
            grain.snapTo(orZero(next.grain()));
            light.snapTo(orZero(next.light()));
            radius.snapTo(nextPill ? 0 : orZero(next.radius()));
            opacity.snapTo(next.opacity() != null ? next.opacity() : 1);
            scale.snapTo(next.scale() != null ? next.scale() : 1);
            shadowSoftness.snapTo(shadow.softness());
            shadowX.snapTo(shadow.offsetX());
            shadowY.snapTo(shadow.offsetY());
            pill = nextPill;
            return;
        }

        setSpec(spec);
        fillStart.animateTo(start, motion);
        fillEnd.animateTo(end, motion);
        borderColor.animateTo(next.borderColor() != null ? next.borderColor() : 0, motion);
        foreground.animateTo(next.foreground() != null ? next.foreground() : 0, motion);
        shadowColor.animateTo(shadow.color(), motion);
        borderWidth.animateTo(next.borderWidth() != null ? next.borderWidth() : 0, motion);
        frost.animateTo(orZero(next.frost()), motion);
        grain.animateTo(orZero(next.grain()), motion);
        light.animateTo(orZero(next.light()), motion);
        // A pill radius depends on the element's height, so it cannot be interpolated as a number. Switching
        // between pill and fixed radii changes immediately; changes between fixed radii animate.
        if (nextPill != pill || previous == null) {
            radius.snapTo(nextPill ? 0 : orZero(next.radius()));
        } else if (!nextPill) {
            radius.animateTo(orZero(next.radius()), motion);
        }
        pill = nextPill;
        opacity.animateTo(next.opacity() != null ? next.opacity() : 1, motion);
        scale.animateTo(next.scale() != null ? next.scale() : 1, motion);
        shadowSoftness.animateTo(shadow.softness(), motion);
        shadowX.animateTo(shadow.offsetX(), motion);
        shadowY.animateTo(shadow.offsetY(), motion);
    }

    private void setSpec(MotionSpec spec) {
        fillStart.setSpec(spec);
        fillEnd.setSpec(spec);
        borderColor.setSpec(spec);
        foreground.setSpec(spec);
        shadowColor.setSpec(spec);
        borderWidth.setSpec(spec);
        frost.setSpec(spec);
        grain.setSpec(spec);
        light.setSpec(spec);
        radius.setSpec(spec);
        opacity.setSpec(spec);
        scale.setSpec(spec);
        shadowSoftness.setSpec(spec);
        shadowX.setSpec(spec);
        shadowY.setSpec(spec);
    }

    public boolean isAnimating() {
        return fillStart.isAnimating() || fillEnd.isAnimating() || borderColor.isAnimating() || foreground.isAnimating()
            || shadowColor.isAnimating() || borderWidth.isAnimating() || frost.isAnimating() || grain.isAnimating()
            || light.isAnimating() || radius.isAnimating() || opacity.isAnimating() || scale.isAnimating()
            || shadowSoftness.isAnimating() || shadowX.isAnimating() || shadowY.isAnimating();
    }

    /** The animated content color, or {@code fallback} when the style sets none. */
    public int foreground(MotionContext motion, int fallback) {
        if (target == null || target.foreground() == null) return fallback;
        return foreground.value(motion);
    }

    public float opacity(MotionContext motion) {
        return opacity.value(motion);
    }

    public float scale(MotionContext motion) {
        return scale.value(motion);
    }

    public TextStyle font(TextStyle fallback) {
        return target().fontOr(fallback);
    }

    public Insets padding(Insets fallback) {
        return target().paddingOr(fallback);
    }

    /** True when the current style draws a visible box. */
    public boolean drawsBox() {
        return target != null && (target.drawsBox() || fillStart.isAnimating() || fillEnd.isAnimating()
            || borderColor.isAnimating() || shadowColor.isAnimating());
    }

    /** Draws the box of the current animated style into a rectangle in canvas coordinates. */
    public void paintBox(PaintContext context, Rect rect) {
        if (!drawsBox() || rect.empty()) return;
        context.surface(rect, corners(rect.width(), rect.height(), context), material(context));
    }

    public void paintBox(PaintContext context, float x, float y, float width, float height) {
        if (width <= 0 || height <= 0) return;
        paintBox(context, new Rect(x, y, width, height));
    }

    /** The animated material. Rebuilt only while values change. */
    public Material material(MotionContext motion) {
        if (materialStale || material == null) {
            int start = fillStart.value(motion);
            int end = fillEnd.value(motion);
            float shadowSoft = Math.max(0, shadowSoftness.value(motion));
            Material.Shadow shadow = shadowSoft <= 0
                ? Material.Shadow.NONE
                : new Material.Shadow(shadowSoft, shadowX.value(motion), shadowY.value(motion), shadowColor.value(motion));
            material = new Material(new Material.Gradient(start, end, gradientAngle), 1,
                unit(frost.value(motion)), unit(grain.value(motion)),
                new Material.Border(Math.max(0, borderWidth.value(motion)), borderColor.value(motion)),
                shadow, unit(light.value(motion)));
            materialStale = isAnimating();
        }
        return material;
    }

    /** Corner radii for a box of the given size. A pill uses half the shorter side. */
    public Corners corners(float width, float height, MotionContext motion) {
        float value = pill ? Math.min(width, height) / 2 : Math.min(Math.max(0, radius.value(motion)), Math.min(width, height) / 2);
        if (corners == null || width != cornersWidth || height != cornersHeight || value != cornersRadius) {
            corners = Corners.uniform(value);
            cornersWidth = width;
            cornersHeight = height;
            cornersRadius = value;
        }
        return corners;
    }

    private static float orZero(Float value) {
        return value == null ? 0 : value;
    }

    private static float unit(float value) {
        return Math.clamp(value, 0, 1);
    }
}
