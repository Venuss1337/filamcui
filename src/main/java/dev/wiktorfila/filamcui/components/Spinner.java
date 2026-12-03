package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.animation.Colors;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.PaintContext;

/**
 * A loading indicator: an arc that rotates while its length breathes, drawn as one antialiased stroke. Use it
 * for waits under a few seconds where progress is unknown. Under reduced motion it becomes a still ring with a
 * slowly pulsing arc, so "busy" is still communicated without movement.
 */
public final class Spinner extends Element<Spinner> {
    private static final int SEGMENTS = 28;
    private final float[] points = new float[(SEGMENTS + 1) * 2];
    private float diameter = 10;
    private Integer color;

    public Spinner() {
        shrink(0);
        label("Loading");
    }

    public Spinner diameter(float units) {
        diameter = units;
        markLayoutDirty();
        return this;
    }

    public Spinner color(int argb) {
        color = argb;
        return this;
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return constraints.clamp(diameter, diameter);
    }

    @Override
    protected String narrationRole() {
        return "busy";
    }

    @Override
    protected void paint(PaintContext context) {
        super.paint(context);
        int ink = color != null ? color : context.theme().colors().accent();
        float radius = Math.min(context.width(), context.height()) / 2 - 1;
        float stroke = Math.max(0.75f, radius * 0.22f);
        float centerX = context.centerX();
        float centerY = context.centerY();
        double time = context.now();

        // A faint full ring for the track.
        drawArc(context, centerX, centerY, radius, 0, Math.PI * 2, stroke, Colors.multiplyAlpha(ink, 0.18f));
        double start;
        double sweep;
        if (context.reducedMotion()) {
            start = -Math.PI / 2;
            sweep = Math.PI * (0.6 + 0.25 * Math.sin(time * 1.5));
        } else {
            // The head turns at a steady rate; the tail chases it, so the arc grows and shrinks once per cycle.
            start = time * Math.PI * 2 * 0.8 - Math.PI / 2;
            sweep = Math.PI * (0.35 + 0.55 * (0.5 + 0.5 * Math.sin(time * 2.6)));
        }
        drawArc(context, centerX, centerY, radius, start, sweep, stroke, ink);
    }

    private void drawArc(PaintContext context, float centerX, float centerY, float radius, double start, double sweep,
                         float stroke, int argb) {
        for (int i = 0; i <= SEGMENTS; i++) {
            double angle = start + sweep * i / SEGMENTS;
            points[i * 2] = centerX + (float) Math.cos(angle) * radius;
            points[i * 2 + 1] = centerY + (float) Math.sin(angle) * radius;
        }
        context.polyline(points, stroke, argb);
    }
}
