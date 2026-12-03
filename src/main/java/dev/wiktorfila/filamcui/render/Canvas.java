package dev.wiktorfila.filamcui.render;

import dev.wiktorfila.filamcui.geometry.Corners;
import dev.wiktorfila.filamcui.geometry.GraphGeometry;
import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.internal.ColorQuadState;
import dev.wiktorfila.filamcui.internal.MeshState;
import dev.wiktorfila.filamcui.internal.StrokeState;
import dev.wiktorfila.filamcui.internal.SurfaceState;
import dev.wiktorfila.filamcui.internal.TextLayout;
import dev.wiktorfila.filamcui.text.TextStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

/**
 * Frame-local drawing API for a Minecraft GUI extraction callback. Create one per frame from the extractor that
 * Minecraft passes to {@code Screen.extractRenderState} or a HUD element, draw, and drop it. Coordinates are GUI
 * units and colors sRGB ARGB. Each call becomes a Minecraft GUI render state, so draw order is submission order.
 */
public final class Canvas {
    /** Horizontal alignment of text relative to its anchor x. */
    public enum Align { LEFT, CENTER, RIGHT }

    private final GuiGraphicsExtractor graphics;
    private Scope scope;
    private float opacity = 1;

    public Canvas(GuiGraphicsExtractor graphics) {
        this.graphics = graphics;
    }

    /**
     * The vanilla extractor this canvas draws into, for Minecraft drawing that FilaMCUI does not wrap. Vanilla
     * calls ignore the canvas opacity, and must be balanced: restore any pose or scissor you push.
     */
    public GuiGraphicsExtractor graphics() {
        return graphics;
    }

    /** The current opacity multiplier from enclosing {@link #transform} scopes, 0 to 1. */
    public float opacity() {
        return opacity;
    }

    /**
     * Draws an item stack, as in an inventory, scaled to {@code size} GUI units (16 is vanilla size). With
     * {@code decorations}, also draws the count and durability bar. Items are rendered by Minecraft and do not fade
     * with the canvas opacity, so this skips drawing below half opacity rather than popping at the end of a fade.
     */
    public void item(ItemStack stack, float x, float y, float size, boolean decorations) {
        if (stack.isEmpty() || opacity < 0.5f || !(size > 0)) return;
        if (visible(new Rect(x, y, size, size)) == null) return;
        float scale = size / 16f;
        graphics.pose().pushMatrix().translate(x, y).scale(scale, scale);
        try {
            graphics.item(stack, 0, 0);
            if (decorations) graphics.itemDecorations(Minecraft.getInstance().font, stack, 0, 0);
        } finally {
            graphics.pose().popMatrix();
        }
    }

    /** Force subsequent elements above earlier strata. Use when composing overlays. */
    public void layer() {
        graphics.nextStratum();
    }

    /**
     * Translates and scales everything drawn until the scope closes, and multiplies its opacity. Close scopes in
     * reverse order, ideally with try-with-resources. Text keeps its pixel size under scaling; use a larger font.
     */
    public Scope transform(float x, float y, float scaleX, float scaleY, float opacity) {
        if (!(scaleX > 0 && scaleY > 0 && Float.isFinite(scaleX) && Float.isFinite(scaleY)
            && Float.isFinite(x) && Float.isFinite(y) && opacity >= 0 && opacity <= 1)) {
            throw new IllegalArgumentException("Invalid canvas transform");
        }
        graphics.pose().pushMatrix().translate(x, y).scale(scaleX, scaleY);
        Scope next = new Scope(false);
        this.opacity *= opacity;
        return next;
    }

    /** Intersect with Minecraft's current scissor. Scissors are axis-aligned. */
    public Scope clip(Rect rect) {
        graphics.scissorStack.push(screenBounds(rect, graphics.pose()));
        return new Scope(true);
    }

    /** A square-cornered rectangle of one color. */
    public void rectangle(Rect rect, int argb) {
        surface(rect, Corners.uniform(0), Material.solid(argb));
    }

    /**
     * A rounded rectangle with a material: fill, border, shadow, grain, key light and optional frost, antialiased
     * in the shader. The shadow is submitted first, so it sits beneath the surface.
     */
    public void surface(Rect rect, Corners corners, Material material) {
        float alpha = opacity * material.opacity();
        if (rect.empty() || alpha <= 0) return;
        var shadow = material.shadow();
        if (shadow.softness() > 0 && (shadow.color() >>> 24) != 0) {
            Rect offset = new Rect(rect.x() + shadow.offsetX(), rect.y() + shadow.offsetY(), rect.width(), rect.height());
            submitSurface(offset, corners, Material.Gradient.solid(shadow.color()), alpha, 0, 0, 0, -shadow.softness(), 0);
        }
        if (material.frost() > 0 || (material.fill().start() >>> 24) != 0
            || (material.fill().end() >>> 24) != 0 || (material.border().color() >>> 24) != 0) {
            submitSurface(rect, corners, material.fill(), alpha, material.frost(), material.grain(), material.light(),
                material.border().width(), material.border().color());
        }
    }

    private void submitSurface(Rect rect, Corners corners, Material.Gradient fill,
                               float alpha, float frost, float grain, float light, float edge, int border) {
        Rect quad = rect.expand(Math.max(0, -edge) + pixel());
        ScreenRectangle bounds = visible(quad);
        if (bounds == null) return;
        graphics.guiRenderState.addGuiElement(new SurfaceState(new Matrix3x2f(graphics.pose()), rect, quad,
            corners, fill, alpha, frost, grain, light, edge, border, graphics.scissorStack.peek(), bounds));
    }

    /** An antialiased segment with butt caps. A zero-length segment draws nothing. */
    public void line(float x0, float y0, float x1, float y1, float width, int argb) {
        if (x0 == x1 && y0 == y1) return;
        Rect bounds = new Rect(Math.min(x0, x1), Math.min(y0, y1), Math.abs(x1 - x0), Math.abs(y1 - y0));
        stroke(new float[]{x0, y0, x1, y1}, bounds, width, argb);
    }

    /** Connected, antialiased path. Points are interleaved XY. Adjacent points must be distinct. */
    public void polyline(float[] xy, float width, int argb) {
        stroke(xy, GraphGeometry.strokeBounds(xy), width, argb);
    }

    private void stroke(float[] xy, Rect rect, float width, int argb) {
        if (!(width > 0 && Float.isFinite(width))) throw new IllegalArgumentException("Invalid stroke width");
        float halfWidth = width * 0.5f;
        float outer = halfWidth + pixel();
        ScreenRectangle bounds = visible(rect.expand(2 * outer));
        int color = faded(argb, 1);
        if (bounds == null || (color >>> 24) == 0) return;
        graphics.guiRenderState.addGuiElement(new StrokeState(new Matrix3x2f(graphics.pose()), GraphGeometry.stroke(xy, outer),
            color, halfWidth, outer, graphics.scissorStack.peek(), bounds));
    }

    /** Filled graph relative to a horizontal baseline. Draw the stroke above it for a crisp edge. */
    public void area(float[] xy, float baseline, int argb) {
        Rect graph = GraphGeometry.bounds(xy);
        float top = Math.min(graph.y(), baseline);
        Rect rect = new Rect(graph.x(), top, graph.width(), Math.max(graph.bottom(), baseline) - top);
        ScreenRectangle bounds = visible(rect);
        int color = faded(argb, 1);
        if (bounds != null && (color >>> 24) != 0) {
            submitMesh(GraphGeometry.area(xy, baseline), color, bounds, TextureSetup.noTexture());
        }
    }

    /**
     * Axis-aligned rectangles, interleaved as x, y, width and height, each with its own sRGB ARGB color.
     * One draw covers the batch. Edges snap to device pixels under an unscaled transform, and a non-empty
     * rectangle keeps at least one device pixel in each dimension, so thin chart columns stay visible and crisp.
     */
    public void rectangles(float[] xywh, int[] colors, int count) {
        if (count < 0 || xywh.length < count * 4 || colors.length < count) throw new IllegalArgumentException("Invalid rectangle batch");
        if (count == 0 || opacity <= 0) return;
        Matrix3x2fc pose = graphics.pose();
        boolean snap = Math.abs(pose.m00() - 1) < 1e-4f && Math.abs(pose.m11() - 1) < 1e-4f && pose.m01() == 0 && pose.m10() == 0;
        int scale = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
        float[] quads = new float[count * 4];
        int[] tints = new int[count];
        float left = Float.POSITIVE_INFINITY, top = Float.POSITIVE_INFINITY;
        float right = Float.NEGATIVE_INFINITY, bottom = Float.NEGATIVE_INFINITY;
        int used = 0;
        for (int i = 0; i < count; i++) {
            float x0 = xywh[i * 4], y0 = xywh[i * 4 + 1];
            float x1 = x0 + xywh[i * 4 + 2], y1 = y0 + xywh[i * 4 + 3];
            int tint = faded(colors[i], 1);
            if (!(x1 > x0 && y1 > y0) || !Float.isFinite(x1) || !Float.isFinite(y1) || (tint >>> 24) == 0) continue;
            if (snap) {
                x0 = snap(x0, pose.m20(), scale);
                y0 = snap(y0, pose.m21(), scale);
                x1 = Math.max(snap(x1, pose.m20(), scale), x0 + 1f / scale);
                y1 = Math.max(snap(y1, pose.m21(), scale), y0 + 1f / scale);
            }
            quads[used * 4] = x0;
            quads[used * 4 + 1] = y0;
            quads[used * 4 + 2] = x1;
            quads[used * 4 + 3] = y1;
            tints[used++] = tint;
            left = Math.min(left, x0);
            top = Math.min(top, y0);
            right = Math.max(right, x1);
            bottom = Math.max(bottom, y1);
        }
        if (used == 0) return;
        ScreenRectangle bounds = visible(new Rect(left, top, right - left, bottom - top));
        if (bounds == null) return;
        graphics.guiRenderState.addGuiElement(new ColorQuadState(new Matrix3x2f(pose), quads, tints, used,
            graphics.scissorStack.peek(), bounds));
    }

    private static float snap(float local, float translation, int scale) {
        return Math.round((local + translation) * scale) / (float) scale - translation;
    }

    /**
     * Draw one line of text with its left, centre or right edge at x and its baseline at y.
     * Glyphs are rasterized for the current GUI scale and aligned to device pixels under an unscaled transform.
     * Prefer a larger {@link TextStyle#size()} to a scaling transform for large text.
     */
    public void text(TextStyle style, CharSequence value, float x, float baseline, int argb, Align align) {
        int tint = faded(argb, 1);
        if ((tint >>> 24) == 0 || value.isEmpty()) return;
        float width = style.width(value);
        float left = switch (align) {
            case LEFT -> x;
            case CENTER -> x - width * 0.5f;
            case RIGHT -> x - width;
        };
        float ascent = Math.max(style.ascent(), style.size());
        ScreenRectangle bounds = visible(new Rect(left - style.size(), baseline - ascent, width + 2 * style.size(), ascent + style.size()));
        if (bounds == null) return;
        TextLayout.draw(graphics, style, value, left, baseline, tint, bounds);
    }

    /** Draw a registered texture. Its texture manager owns upload, reload and disposal. */
    public void image(Identifier texture, Rect rect, int tint) {
        ScreenRectangle bounds = visible(rect);
        int color = faded(tint, 1);
        if (bounds == null || (color >>> 24) == 0) return;
        var image = Minecraft.getInstance().getTextureManager().getTexture(texture);
        float[] quad = {rect.x(), rect.y(), rect.x(), rect.bottom(), rect.right(), rect.bottom(), rect.right(), rect.y()};
        submitMesh(quad, color, bounds,
            TextureSetup.singleTexture(image.getTextureView(), image.getSampler()));
    }

    /** Use a styled Component to select a custom resource-pack font. */
    public void text(Font font, Component value, float x, float y, int argb, Align align) {
        int tint = faded(argb, 1);
        if ((tint >>> 24) == 0) return;
        float offset = switch (align) {
            case LEFT -> 0;
            case CENTER -> font.width(value) * 0.5f;
            case RIGHT -> font.width(value);
        };
        graphics.pose().pushMatrix().translate(x - offset, y);
        try {
            graphics.text(font, value, 0, 0, tint, false);
        } finally {
            graphics.pose().popMatrix();
        }
    }

    /** The width of a Minecraft text component in its font, in GUI units. */
    public static int textWidth(Font font, Component value) {
        return font.width(value);
    }

    private void submitMesh(float[] xy, int color, ScreenRectangle bounds, TextureSetup texture) {
        var pipeline = texture.texure0() == null ? MeshState.UNCULLED : RenderPipelines.GUI_TEXTURED;
        graphics.guiRenderState.addGuiElement(new MeshState(new Matrix3x2f(graphics.pose()), xy, color,
            texture, pipeline, graphics.scissorStack.peek(), bounds));
    }

    private int faded(int argb, float factor) {
        return (Math.round((argb >>> 24) * opacity * factor) << 24) | (argb & 0x00FFFFFF);
    }

    private float pixel() {
        Matrix3x2fc pose = graphics.pose();
        double scale = Math.min(Math.hypot(pose.m00(), pose.m01()), Math.hypot(pose.m10(), pose.m11()));
        return (float) (1 / (Math.max(scale, 0.0001) * Minecraft.getInstance().getWindow().getGuiScale()));
    }

    private ScreenRectangle visible(Rect rect) {
        if (rect.empty()) return null;
        ScreenRectangle viewport = new ScreenRectangle(0, 0, graphics.guiWidth(), graphics.guiHeight());
        ScreenRectangle clip = graphics.scissorStack.peek();
        return screenBounds(rect, graphics.pose()).intersection(clip == null ? viewport : clip);
    }

    /** The pixel-aligned screen rectangle covering {@code rect} after the pose, used for scissors and culling. */
    static ScreenRectangle screenBounds(Rect rect, Matrix3x2fc matrix) {
        if (rect.empty()) return ScreenRectangle.empty();
        float x = rect.x(), y = rect.y(), r = rect.right(), b = rect.bottom();
        float x0 = matrix.m00() * x + matrix.m10() * y + matrix.m20();
        float x1 = matrix.m00() * x + matrix.m10() * b + matrix.m20();
        float x2 = matrix.m00() * r + matrix.m10() * y + matrix.m20();
        float x3 = matrix.m00() * r + matrix.m10() * b + matrix.m20();
        float y0 = matrix.m01() * x + matrix.m11() * y + matrix.m21();
        float y1 = matrix.m01() * x + matrix.m11() * b + matrix.m21();
        float y2 = matrix.m01() * r + matrix.m11() * y + matrix.m21();
        float y3 = matrix.m01() * r + matrix.m11() * b + matrix.m21();
        int left = (int) Math.floor(Math.min(Math.min(x0, x1), Math.min(x2, x3)));
        int top = (int) Math.floor(Math.min(Math.min(y0, y1), Math.min(y2, y3)));
        int right = (int) Math.ceil(Math.max(Math.max(x0, x1), Math.max(x2, x3)));
        int bottom = (int) Math.ceil(Math.max(Math.max(y0, y1), Math.max(y2, y3)));
        return new ScreenRectangle(left, top, right - left, bottom - top);
    }

    /** A transform or clip in effect until closed. Scopes must close in the reverse order they opened. */
    public final class Scope implements AutoCloseable {
        private final Scope previous = scope;
        private final float previousOpacity = opacity;
        private final boolean clip;
        private boolean closed;

        private Scope(boolean clip) {
            this.clip = clip;
            scope = this;
        }

        @Override
        public void close() {
            if (closed) return;
            if (scope != this) throw new IllegalStateException("Close canvas scopes in reverse order");
            if (clip) graphics.scissorStack.pop();
            else graphics.pose().popMatrix();
            opacity = previousOpacity;
            scope = previous;
            closed = true;
        }
    }
}
