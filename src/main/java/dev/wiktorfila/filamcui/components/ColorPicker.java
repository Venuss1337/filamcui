package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.geometry.Corners;
import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.FlexLayout;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.render.Material;
import dev.wiktorfila.filamcui.ui.CursorKind;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.PaintContext;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import java.util.Locale;

/**
 * Picks a color: a saturation and brightness square, a hue strip, an optional opacity strip, a swatch and a hex
 * field. The value is an sRGB ARGB integer.
 *
 * <h2>How the picker is drawn</h2>
 * Everything is ordinary gradients, so it costs no textures. The square is the pure hue faded in from white
 * horizontally (saturation), with black faded in from transparent vertically on top (brightness): exactly the HSV
 * model. The hue strip is six gradient segments through red, yellow, green, cyan, blue and magenta.
 *
 * <p>Hue is kept separately from the color, so dragging brightness to black and back does not lose the hue.
 */
public final class ColorPicker extends ValueControl<Integer, ColorPicker> {
    private static final int[] HUES = {0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF, 0xFF0000FF, 0xFFFF00FF, 0xFFFF0000};
    private final FlexLayout column = new FlexLayout(Axis.VERTICAL);
    private final Square square = new Square();
    private final Strip hueStrip = new Strip(true);
    private final Strip alphaStrip = new Strip(false);
    private final TextField hex = new TextField();
    private final Swatch swatch = new Swatch();
    private float hue;
    private float saturation;
    private float brightness = 1;
    private float alpha = 1;
    private boolean showAlpha;

    public ColorPicker() {
        super(0xFF6DA7EC);
        column.setGap(6);
        column.setAlignItems(Align.STRETCH);
        hex.maxLength(9).filter(codepoint -> Character.digit(codepoint, 16) >= 0 || codepoint == '#');
        hex.width(60).onChange(this::hexTyped);
        Flex footer = new Flex(Axis.HORIZONTAL).gap(6).align(Align.CENTER).add(swatch, hex.grow(1));
        addChild(square);
        addChild(hueStrip);
        addChild(alphaStrip.visible(false));
        addChild(footer);
        width(140);
    }

    /** Shows the opacity strip and lets the value carry alpha. */
    public ColorPicker withAlpha() {
        showAlpha = true;
        alphaStrip.visible(true);
        return this;
    }

    @Override
    protected boolean defaultFocusable() {
        return false;
    }

    @Override
    protected void valueShown(Integer argb, boolean first) {
        int color = argb == null ? 0xFFFFFFFF : argb;
        float[] hsv = toHsv(color);
        // Keep the current hue when the color has none (greys), so the square keeps its tint.
        if (hsv[1] > 0.001f && hsv[2] > 0.001f) hue = hsv[0];
        saturation = hsv[1];
        brightness = hsv[2];
        alpha = (color >>> 24) / 255f;
        String text = hexOf(color);
        if (!hex.isFocused() && !text.equalsIgnoreCase(hex.value())) hex.value(text);
    }

    private void apply() {
        int rgb = fromHsv(hue, saturation, brightness);
        int a = showAlpha ? Math.round(alpha * 255) : 255;
        commit(a << 24 | rgb & 0xFFFFFF);
    }

    private void hexTyped(String text) {
        String digits = text.startsWith("#") ? text.substring(1) : text;
        if (digits.length() != 6 && digits.length() != 8) return;
        try {
            long parsed = Long.parseLong(digits, 16);
            int argb = digits.length() == 6 ? (int) (0xFF000000L | parsed) : (int) parsed;
            commit(argb);
        } catch (NumberFormatException ignored) {
            // Incomplete input: wait for more characters.
        }
    }

    private String hexOf(int argb) {
        return showAlpha ? String.format(Locale.ROOT, "#%08X", argb) : String.format(Locale.ROOT, "#%06X", argb & 0xFFFFFF);
    }

    /** Hue 0 to 1, saturation 0 to 1, value (brightness) 0 to 1. */
    static float[] toHsv(int argb) {
        float red = (argb >>> 16 & 255) / 255f;
        float green = (argb >>> 8 & 255) / 255f;
        float blue = (argb & 255) / 255f;
        float max = Math.max(red, Math.max(green, blue));
        float min = Math.min(red, Math.min(green, blue));
        float delta = max - min;
        float h;
        if (delta == 0) h = 0;
        else if (max == red) h = ((green - blue) / delta) % 6;
        else if (max == green) h = (blue - red) / delta + 2;
        else h = (red - green) / delta + 4;
        h /= 6;
        if (h < 0) h += 1;
        return new float[]{h, max == 0 ? 0 : delta / max, max};
    }

    /** The standard HSV to RGB conversion over the six hue sectors. Returns 0xFFRRGGBB. */
    static int fromHsv(float h, float s, float v) {
        float sector = (h % 1 + 1) % 1 * 6;
        int index = (int) Math.floor(sector);
        float f = sector - index;
        float p = v * (1 - s);
        float q = v * (1 - s * f);
        float t = v * (1 - s * (1 - f));
        float r, g, b;
        switch (index % 6) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return 0xFF000000 | Math.round(r * 255) << 16 | Math.round(g * 255) << 8 | Math.round(b * 255);
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return column.measure(children(), constraints);
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        column.arrange(children(), x, y, width, height);
    }

    private static Material gradient(int start, int end, float degrees) {
        return new Material(new Material.Gradient(start, end, degrees), 1, 0, 0, Material.Border.NONE, Material.Shadow.NONE, 0);
    }

    /** Saturation left to right, brightness top to bottom. */
    private final class Square extends Element<Square> {
        Square() {
            aspectRatio(1.6f);
        }

        @Override
        protected Size measureContent(Constraints constraints) {
            return constraints.clamp(140, 88);
        }

        @Override
        protected CursorKind cursorKind() {
            return CursorKind.POINTER;
        }

        @Override
        protected boolean onPointerDown(PointerEvent event) {
            if (!event.isPrimary()) return false;
            pick(event);
            return true;
        }

        @Override
        protected void onPointerDrag(PointerEvent event) {
            pick(event);
        }

        private void pick(PointerEvent event) {
            saturation = Math.clamp(event.x() / Math.max(1, width()), 0, 1);
            brightness = 1 - Math.clamp(event.y() / Math.max(1, height()), 0, 1);
            apply();
        }

        @Override
        protected void paint(PaintContext context) {
            Rect bounds = context.bounds();
            Corners corners = Corners.uniform(context.theme().shape().small());
            context.surface(bounds, corners, gradient(0xFFFFFFFF, fromHsv(hue, 1, 1), 0));
            context.surface(bounds, corners, gradient(0x00000000, 0xFF000000, 90));
            float x = context.x() + saturation * context.width();
            float y = context.y() + (1 - brightness) * context.height();
            float ring = 4;
            context.surface(new Rect(x - ring, y - ring, ring * 2, ring * 2), Corners.uniform(ring),
                new Material(Material.Gradient.solid(0), 1, 0, 0, new Material.Border(1.2f, 0xFFFFFFFF),
                    new Material.Shadow(2, 0, 0.5f, 0x80000000), 0));
        }
    }

    /** A horizontal strip for hue or opacity. */
    private final class Strip extends Element<Strip> {
        private final boolean isHue;

        Strip(boolean isHue) {
            this.isHue = isHue;
        }

        @Override
        protected Size measureContent(Constraints constraints) {
            return constraints.clamp(140, 7);
        }

        @Override
        protected CursorKind cursorKind() {
            return CursorKind.POINTER;
        }

        @Override
        protected boolean onPointerDown(PointerEvent event) {
            if (!event.isPrimary()) return false;
            pick(event);
            return true;
        }

        @Override
        protected void onPointerDrag(PointerEvent event) {
            pick(event);
        }

        private void pick(PointerEvent event) {
            float fraction = Math.clamp(event.x() / Math.max(1, width()), 0, 1);
            if (isHue) hue = Math.min(fraction, 0.9999f);
            else alpha = fraction;
            apply();
        }

        @Override
        protected void paint(PaintContext context) {
            Rect bounds = context.bounds();
            Corners none = Corners.uniform(0);
            if (isHue) {
                float segment = bounds.width() / 6;
                for (int i = 0; i < 6; i++) {
                    // Segments overlap by a fraction of a unit so no seam shows between them.
                    float overlap = i < 5 ? 0.5f : 0;
                    context.surface(new Rect(bounds.x() + i * segment, bounds.y(), segment + overlap, bounds.height()), none,
                        gradient(HUES[i], HUES[i + 1], 0));
                }
            } else {
                int rgb = fromHsv(hue, saturation, brightness) & 0xFFFFFF;
                context.surface(bounds, none, gradient(rgb, 0xFF000000 | rgb, 0));
            }
            float position = isHue ? hue : alpha;
            float x = bounds.x() + position * bounds.width();
            float handle = 2.5f;
            context.surface(new Rect(x - handle, bounds.y() - 1, handle * 2, bounds.height() + 2), Corners.uniform(1.25f),
                new Material(Material.Gradient.solid(0xFFFFFFFF), 1, 0, 0, new Material.Border(0.5f, 0x66000000),
                    new Material.Shadow(2, 0, 0.5f, 0x80000000), 0));
        }
    }

    /** The current color. */
    private final class Swatch extends Element<Swatch> {
        @Override
        protected Size measureContent(Constraints constraints) {
            return constraints.clamp(16, 12);
        }

        @Override
        protected void paint(PaintContext context) {
            Integer color = value();
            context.surface(context.bounds(), Corners.uniform(context.theme().shape().small()),
                new Material(Material.Gradient.solid(color == null ? 0 : color), 1, 0, 0,
                    new Material.Border(context.theme().shape().line(), context.theme().colors().border()), Material.Shadow.NONE, 0));
        }
    }
}
