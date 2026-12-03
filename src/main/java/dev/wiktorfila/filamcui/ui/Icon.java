package dev.wiktorfila.filamcui.ui;

import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.render.Canvas;
import java.util.Objects;
import net.minecraft.resources.Identifier;

/**
 * Something that draws itself into a square. FilaMCUI's built-in vector icons are in {@link Icons}. Make your own
 * from a texture with {@link #texture}, or draw vector shapes with an {@link IconPen}:
 *
 * <pre>{@code
 * Icon diamond = Icon.vector(pen -> pen.path(8, 2, 14, 8, 8, 14, 2, 8, 8, 2));
 * }</pre>
 */
@FunctionalInterface
public interface Icon {
    /** Draws the icon centred in the square at (x, y) of side {@code size}, in canvas coordinates. */
    void draw(Canvas canvas, float x, float y, float size, int argb);

    /** An icon drawn with strokes and dots on a 16-unit grid, scaled to any size. */
    static Icon vector(IconPen.Drawing drawing) {
        Objects.requireNonNull(drawing);
        return (canvas, x, y, size, argb) -> drawing.draw(new IconPen(canvas, x, y, size, argb));
    }

    /** A texture, such as {@code yourmod:textures/gui/icon/map.png}, tinted by the icon color. */
    static Icon texture(Identifier texture) {
        Objects.requireNonNull(texture);
        return (canvas, x, y, size, argb) -> canvas.image(texture, new Rect(x, y, size, size), argb);
    }

    /**
     * Like {@link #texture} but drawn in its own colors: only the icon color's alpha applies, so fades still work.
     */
    static Icon fullColorTexture(Identifier texture) {
        Objects.requireNonNull(texture);
        return (canvas, x, y, size, argb) -> canvas.image(texture, new Rect(x, y, size, size), argb | 0x00FFFFFF);
    }
}
