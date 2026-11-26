package dev.wiktorfila.filamcui.geometry;

/** Plot fills and connected stroke geometry independent of Minecraft. */
public final class GraphGeometry {
    private GraphGeometry() {}

    /** Bounds of a plot with strictly increasing X. */
    public static Rect bounds(float[] xy) {
        return bounds(xy, true);
    }

    /** Bounds of an open path. Adjacent points must be distinct. */
    public static Rect strokeBounds(float[] xy) {
        return bounds(xy, false);
    }

    private static Rect bounds(float[] xy, boolean plot) {
        if (xy.length < 4 || (xy.length & 1) != 0) {
            throw new IllegalArgumentException("Expected at least two XY pairs");
        }
        float left = Float.POSITIVE_INFINITY;
        float top = Float.POSITIVE_INFINITY;
        float right = Float.NEGATIVE_INFINITY;
        float bottom = Float.NEGATIVE_INFINITY;
        for (int i = 0; i < xy.length; i += 2) {
            float x = xy[i], y = xy[i + 1];
            if (!Float.isFinite(x) || !Float.isFinite(y)) {
                throw new IllegalArgumentException("Path coordinates must be finite");
            }
            if (i > 0 && (plot ? x <= xy[i - 2] : x == xy[i - 2] && y == xy[i - 1])) {
                throw new IllegalArgumentException(plot ? "Plot X coordinates must increase" : "Adjacent points must be distinct");
            }
            left = Math.min(left, x);
            right = Math.max(right, x);
            top = Math.min(top, y);
            bottom = Math.max(bottom, y);
        }
        return new Rect(left, top, right - left, bottom - top);
    }

    public static float[] area(float[] xy, float baseline) {
        if (!Float.isFinite(baseline)) throw new IllegalArgumentException("Non-finite baseline");
        int count = 0;
        for (int i = 0; i < xy.length - 2; i += 2) {
            count += crosses(xy[i + 1], xy[i + 3], baseline) ? 2 : 1;
        }
        float[] quads = new float[count * 8];
        int j = 0;
        for (int i = 0; i < xy.length - 2; i += 2) {
            float x = xy[i], y = xy[i + 1], nextX = xy[i + 2], nextY = xy[i + 3];
            if (crosses(y, nextY, baseline)) {
                float crossing = x + (nextX - x) * (baseline - y) / (nextY - y);
                quad(quads, j, x, y, x, baseline, crossing, baseline, crossing, baseline);
                x = crossing;
                y = baseline;
                j += 8;
            }
            quad(quads, j, x, y, x, baseline, nextX, baseline, nextX, nextY);
            j += 8;
        }
        return quads;
    }

    private static boolean crosses(float first, float second, float baseline) {
        return first < baseline && second > baseline || first > baseline && second < baseline;
    }

    public static float[] stroke(float[] xy, float outer) {
        int count = xy.length / 2;
        float[] strip = new float[count * 4];
        for (int i = 0; i < count; i++) {
            int j = i * 2;
            int previous = Math.max(0, i - 1) * 2;
            int next = Math.min(count - 1, i + 1) * 2;
            float ax = xy[j] - xy[previous], ay = xy[j + 1] - xy[previous + 1];
            float bx = xy[next] - xy[j], by = xy[next + 1] - xy[j + 1];
            if (i == 0) { ax = bx; ay = by; }
            if (i == count - 1) { bx = ax; by = ay; }
            double a = Math.hypot(ax, ay);
            double b = Math.hypot(bx, by);
            double mx = -ay / a - by / b;
            double my = ax / a + bx / b;
            double length = Math.hypot(mx, my);
            if (length < 1e-6) {
                // At a reversal the bisector is undefined. Use the outgoing perpendicular.
                mx = -by / b;
                my = bx / b;
            } else {
                mx /= length;
                my /= length;
            }
            double factor = 1 / Math.max(0.5, mx * (-by / b) + my * (bx / b));
            float normalX = (float) (mx * factor);
            float normalY = (float) (my * factor);
            int k = i * 4;
            offset(strip, k, xy[j], xy[j + 1], normalX, normalY, -outer);
            offset(strip, k + 2, xy[j], xy[j + 1], normalX, normalY, outer);
        }
        return strip;
    }

    private static void offset(float[] out, int i, float x, float y, float nx, float ny, float distance) {
        out[i] = x + nx * distance;
        out[i + 1] = y + ny * distance;
    }

    private static void quad(float[] out, int i, float x0, float y0, float x1, float y1,
                             float x2, float y2, float x3, float y3) {
        out[i] = x0;
        out[i + 1] = y0;
        out[i + 2] = x1;
        out[i + 3] = y1;
        out[i + 4] = x2;
        out[i + 5] = y2;
        out[i + 6] = x3;
        out[i + 7] = y3;
    }
}
