package dev.wiktorfila.filamcui.ui;

import dev.wiktorfila.filamcui.animation.MotionContext;
import dev.wiktorfila.filamcui.geometry.Corners;
import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.render.Canvas;
import dev.wiktorfila.filamcui.render.Material;
import dev.wiktorfila.filamcui.style.InteractionState;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.text.TextStyle;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * What an element receives when it paints: where it is, its theme and interaction state, the inherited content
 * color, the clock, and drawing methods.
 *
 * <h2>Coordinates</h2>
 * Drawing uses canvas coordinates. The element occupies {@link #bounds()}, from ({@link #x()}, {@link #y()}) to
 * ({@link #right()}, {@link #bottom()}), already moved by its parents' positions and scroll offsets and snapped to
 * device pixels. Visual transforms such as a press scale are applied by the canvas, so ignore them here.
 *
 * <h2>Content color</h2>
 * {@link #contentColor()} is the foreground of the nearest styled ancestor, animated, so a label inside a button
 * follows the button's hover color without any wiring. Text and icons use it unless told otherwise.
 *
 * <p>In headless tests there is no canvas: drawing methods do nothing and layout and input still work.
 */
public final class PaintContext implements MotionContext {
    /** A clip or transform that ends when closed. Use with try-with-resources. */
    @FunctionalInterface
    public interface Scope extends AutoCloseable {
        @Override
        void close();
    }

    private static final Scope NO_SCOPE = () -> {};

    private final UiRoot root;
    private Canvas canvas;
    private Theme theme;
    private float x;
    private float y;
    private float width;
    private float height;
    private int states;
    private int contentColor;

    PaintContext(UiRoot root) {
        this.root = root;
    }

    void begin(Canvas canvas) {
        this.canvas = canvas;
    }

    void set(Theme theme, float x, float y, float width, float height, int states, int contentColor) {
        this.theme = theme;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.states = states;
        this.contentColor = contentColor;
    }

    void setContentColor(int color) {
        contentColor = color;
    }

    // Where and what

    public float x() { return x; }
    public float y() { return y; }
    public float width() { return width; }
    public float height() { return height; }
    public float right() { return x + width; }
    public float bottom() { return y + height; }
    public float centerX() { return x + width * 0.5f; }
    public float centerY() { return y + height * 0.5f; }

    public Rect bounds() {
        return new Rect(x, y, Math.max(0, width), Math.max(0, height));
    }

    public Theme theme() { return theme; }

    /** Active {@link InteractionState} bits of the element being painted. */
    public int states() { return states; }

    public boolean is(InteractionState state) { return state.in(states); }

    /** The inherited foreground color for text and icons. */
    public int contentColor() { return contentColor; }

    /** The theme's font for a role. */
    public TextStyle font(TextRole role) { return theme.font(role); }

    public UiRoot root() { return root; }

    @Override public double now() { return root.now(); }
    @Override public boolean reducedMotion() { return root.reducedMotion(); }

    /** False in headless tests. Drawing methods do nothing then. */
    public boolean hasCanvas() { return canvas != null; }

    /** The low-level canvas, for drawing this class does not wrap. Check {@link #hasCanvas()} first in shared code. */
    public Canvas canvas() {
        if (canvas == null) throw new IllegalStateException("No canvas: this interface is running headless");
        return canvas;
    }

    // Drawing. All coordinates are canvas coordinates.

    public void surface(Rect rect, Corners corners, Material material) {
        if (canvas != null) canvas.surface(rect, corners, material);
    }

    public void rectangle(Rect rect, int argb) {
        if (canvas != null) canvas.rectangle(rect, argb);
    }

    public void rectangle(float left, float top, float rectWidth, float rectHeight, int argb) {
        if (canvas != null && rectWidth > 0 && rectHeight > 0) canvas.rectangle(new Rect(left, top, rectWidth, rectHeight), argb);
    }

    /** A rounded rectangle in a single color. */
    public void roundedRectangle(float left, float top, float rectWidth, float rectHeight, float radius, int argb) {
        if (canvas == null || rectWidth <= 0 || rectHeight <= 0) return;
        float clamped = Math.min(radius, Math.min(rectWidth, rectHeight) / 2);
        canvas.surface(new Rect(left, top, rectWidth, rectHeight), Corners.uniform(clamped), Material.solid(argb));
    }

    /** One line of text with its left edge at {@code left} and its baseline at {@code baseline}. */
    public void text(TextStyle style, CharSequence text, float left, float baseline, int argb) {
        if (canvas != null) canvas.text(style, text, left, baseline, argb, Canvas.Align.LEFT);
    }

    public void text(TextStyle style, CharSequence text, float anchorX, float baseline, int argb, Canvas.Align align) {
        if (canvas != null) canvas.text(style, text, anchorX, baseline, argb, align);
    }

    /** The baseline that centres a style's capitals vertically between {@code top} and {@code top + boxHeight}. */
    public static float centeredBaseline(float top, float boxHeight, TextStyle style) {
        return top + (boxHeight + style.capHeight()) / 2;
    }

    public void line(float x0, float y0, float x1, float y1, float lineWidth, int argb) {
        if (canvas != null) canvas.line(x0, y0, x1, y1, lineWidth, argb);
    }

    /** A connected path of interleaved x and y coordinates. Adjacent points must differ. */
    public void polyline(float[] xy, float lineWidth, int argb) {
        if (canvas != null) canvas.polyline(xy, lineWidth, argb);
    }

    /** The area between a plot of increasing x and a horizontal baseline. */
    public void area(float[] xy, float baseline, int argb) {
        if (canvas != null) canvas.area(xy, baseline, argb);
    }

    /** Many axis-aligned rectangles in one draw, interleaved as x, y, width and height. */
    public void rectangles(float[] xywh, int[] colors, int count) {
        if (canvas != null) canvas.rectangles(xywh, colors, count);
    }

    public void image(Identifier texture, Rect rect, int tint) {
        if (canvas != null) canvas.image(texture, rect, tint);
    }

    public void item(ItemStack stack, float left, float top, float size, boolean decorations) {
        if (canvas != null) canvas.item(stack, left, top, size, decorations);
    }

    /** Draws one of FilaMCUI's vector icons centred in a square of {@code size}. */
    public void icon(Icon icon, float left, float top, float size, int argb) {
        if (canvas != null) icon.draw(canvas, left, top, size, argb);
    }

    /** Clips drawing to an axis-aligned rectangle until the scope closes. */
    public Scope clip(Rect rect) {
        if (canvas == null) return NO_SCOPE;
        Canvas.Scope scope = canvas.clip(rect);
        return scope::close;
    }

    /** Translates, scales and fades drawing until the scope closes. */
    public Scope transform(float translateX, float translateY, float scaleX, float scaleY, float opacity) {
        if (canvas == null) return NO_SCOPE;
        Canvas.Scope scope = canvas.transform(translateX, translateY, scaleX, scaleY, Math.clamp(opacity, 0, 1));
        return scope::close;
    }

    /** Fades drawing until the scope closes. */
    public Scope fade(float opacity) {
        return transform(0, 0, 1, 1, opacity);
    }
}
