package dev.wiktorfila.filamcui.ui;

import dev.wiktorfila.filamcui.geometry.Corners;
import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.render.Canvas;
import dev.wiktorfila.filamcui.render.Material;

/**
 * Draws vector icons on a 16 by 16 design grid, mapped to the icon's square. Strokes use one weight that scales
 * with the icon: thin enough to look refined at large sizes, never thinner than half a GUI unit so small icons
 * stay legible.
 *
 * <p>Shapes:
 * <ul>
 *   <li>{@link #path}: a connected stroke through points.</li>
 *   <li>{@link #ring} and {@link #dot}: a stroked or filled circle, drawn as a rounded rectangle, which the surface
 *   shader antialiases perfectly.</li>
 *   <li>{@link #box}: a stroked or filled rounded rectangle.</li>
 *   <li>{@link #triangle}: a filled triangle with one vertical edge, as used by play and disclosure arrows.</li>
 * </ul>
 */
public final class IconPen {
    /** Icon artwork: calls on the pen in grid units. */
    @FunctionalInterface
    public interface Drawing {
        void draw(IconPen pen);
    }

    public static final float GRID = 16;
    private final Canvas canvas;
    private final float x;
    private final float y;
    private final float unit;
    private final int color;
    private final float stroke;

    IconPen(Canvas canvas, float x, float y, float size, int color) {
        this.canvas = canvas;
        this.x = x;
        this.y = y;
        this.unit = size / GRID;
        this.color = color;
        this.stroke = Math.max(0.5f, size * 0.085f);
    }

    /** The stroke width in grid units, for artwork that needs to inset by it. */
    public float strokeInGrid() {
        return stroke / unit;
    }

    /** A connected stroke through points given as x, y pairs in grid units. */
    public void path(float... points) {
        if (points.length < 4) return;
        float[] mapped = new float[points.length];
        for (int i = 0; i < points.length; i += 2) {
            mapped[i] = x + points[i] * unit;
            mapped[i + 1] = y + points[i + 1] * unit;
        }
        canvas.polyline(mapped, stroke, color);
    }

    public void line(float x0, float y0, float x1, float y1) {
        canvas.line(x + x0 * unit, y + y0 * unit, x + x1 * unit, y + y1 * unit, stroke, color);
    }

    /** A stroked circle. */
    public void ring(float centerX, float centerY, float radius) {
        float r = radius * unit + stroke / 2;
        Rect rect = new Rect(x + centerX * unit - r, y + centerY * unit - r, 2 * r, 2 * r);
        canvas.surface(rect, Corners.uniform(r), new Material(Material.Gradient.solid(0), 1, 0, 0,
            new Material.Border(stroke, color), Material.Shadow.NONE, 0));
    }

    /** A filled circle. */
    public void dot(float centerX, float centerY, float radius) {
        float r = radius * unit;
        canvas.surface(new Rect(x + centerX * unit - r, y + centerY * unit - r, 2 * r, 2 * r), Corners.uniform(r),
            Material.solid(color));
    }

    /** A rounded rectangle, filled or stroked. */
    public void box(float left, float top, float boxWidth, float boxHeight, float radius, boolean filled) {
        Rect rect = new Rect(x + left * unit, y + top * unit, boxWidth * unit, boxHeight * unit);
        float clamped = Math.min(radius * unit, Math.min(rect.width(), rect.height()) / 2);
        Material material = filled
            ? Material.solid(color)
            : new Material(Material.Gradient.solid(0), 1, 0, 0, new Material.Border(stroke, color), Material.Shadow.NONE, 0);
        canvas.surface(rect, Corners.uniform(clamped), material);
    }

    /**
     * A filled triangle with a vertical edge from (edgeX, top) to (edgeX, bottom) and its apex at (apexX, apexY).
     * Drawn as two filled plot areas meeting at the apex height.
     */
    public void triangle(float edgeX, float top, float bottom, float apexX, float apexY) {
        float left = Math.min(edgeX, apexX);
        float right = Math.max(edgeX, apexX);
        if (right - left < 1e-3f) return;
        boolean pointsRight = apexX > edgeX;
        float baseline = y + apexY * unit;
        float[] upper = pointsRight
            ? new float[]{x + edgeX * unit, y + top * unit, x + apexX * unit, baseline}
            : new float[]{x + apexX * unit, baseline, x + edgeX * unit, y + top * unit};
        float[] lower = pointsRight
            ? new float[]{x + edgeX * unit, y + bottom * unit, x + apexX * unit, baseline}
            : new float[]{x + apexX * unit, baseline, x + edgeX * unit, y + bottom * unit};
        canvas.area(upper, baseline, color);
        canvas.area(lower, baseline, color);
        // Plot areas have hard edges. A thin stroke around the outline antialiases them.
        float[] outline = {
            x + edgeX * unit, y + top * unit,
            x + apexX * unit, baseline,
            x + edgeX * unit, y + bottom * unit,
            x + edgeX * unit, y + top * unit};
        canvas.polyline(outline, Math.max(0.35f, stroke * 0.45f), color);
    }
}
