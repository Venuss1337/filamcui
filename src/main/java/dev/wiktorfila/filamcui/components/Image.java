package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.PaintContext;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.resources.Identifier;

/**
 * A texture managed by Minecraft's texture manager: a GUI image, a server icon, a screenshot. The texture
 * manager owns loading, reloading and disposal.
 *
 * <p>Give the image a size, or an {@link #aspectRatio} and a width. {@link #tint} multiplies its colors; the default
 * leaves it unchanged. A server icon whose identifier changes as it loads can use {@link #Image(Supplier, float, float)}.
 */
public final class Image extends Element<Image> {
    private final Supplier<Identifier> texture;
    private final float naturalWidth;
    private final float naturalHeight;
    private int tint = 0xFFFFFFFF;

    public Image(Identifier texture, float width, float height) {
        Objects.requireNonNull(texture);
        this.texture = () -> texture;
        this.naturalWidth = width;
        this.naturalHeight = height;
    }

    /** An image whose texture can change, for example from a placeholder to a loaded server icon. */
    public Image(Supplier<Identifier> texture, float width, float height) {
        this.texture = Objects.requireNonNull(texture);
        this.naturalWidth = width;
        this.naturalHeight = height;
    }

    public Image tint(int argb) {
        tint = argb;
        return this;
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return constraints.clamp(naturalWidth, naturalHeight);
    }

    @Override
    protected void paint(PaintContext context) {
        super.paint(context);
        Identifier current = texture.get();
        if (current == null) return;
        var padding = layoutProperties().padding();
        context.image(current, new Rect(context.x() + padding.left(), context.y() + padding.top(),
            Math.max(0, context.width() - padding.horizontal()), Math.max(0, context.height() - padding.vertical())), tint);
    }
}
