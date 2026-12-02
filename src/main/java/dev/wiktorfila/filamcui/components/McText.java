package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.render.Canvas;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.PaintContext;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * A Minecraft text {@link Component} drawn with the game's font: chat formatting, colors, translations, custom
 * resource-pack fonts and server messages such as a server's description (MOTD).
 *
 * <p>Use it for text that comes from the game or a server. For your own interface text, {@code Ui.text} gives
 * better typography. Lines wrap to the available width; {@link #scale} enlarges the font by whole steps for crisp
 * pixels. Uncolored parts take the inherited content color.
 */
public final class McText extends Element<McText> {
    private Supplier<Component> component;
    private float scale = 1;
    private boolean shadow;
    private Component laidOut;
    private float laidOutWidth = -1;
    private List<FormattedCharSequence> lines = List.of();

    public McText(Component component) {
        Objects.requireNonNull(component);
        this.component = () -> component;
    }

    /** Text that follows a getter, checked every frame. */
    public McText(Supplier<Component> component) {
        this.component = Objects.requireNonNull(component);
        watch(component, ignored -> markLayoutDirty());
    }

    /** Enlarges the font. Whole numbers keep it pixel-crisp. */
    public McText scale(float value) {
        scale = value;
        markLayoutDirty();
        return this;
    }

    /** Draws vanilla's drop shadow, for text over busy backgrounds. */
    public McText shadow(boolean value) {
        shadow = value;
        return this;
    }

    @Override
    protected String defaultLabel() {
        return component.get().getString();
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        var font = Minecraft.getInstance().font;
        Component current = component.get();
        float available = constraints.hasBoundedWidth() ? constraints.maxWidth() / scale : Float.POSITIVE_INFINITY;
        if (!current.equals(laidOut) || available != laidOutWidth) {
            int wrapWidth = Float.isFinite(available) ? Math.max(1, (int) Math.floor(available)) : Integer.MAX_VALUE;
            lines = font.split(current, wrapWidth);
            laidOut = current;
            laidOutWidth = available;
        }
        float width = 0;
        for (FormattedCharSequence line : lines) width = Math.max(width, font.width(line));
        return constraints.clamp(width * scale, Math.max(1, lines.size()) * font.lineHeight * scale);
    }

    @Override
    protected void paint(PaintContext context) {
        super.paint(context);
        if (!context.hasCanvas()) return;
        var font = Minecraft.getInstance().font;
        Canvas canvas = context.canvas();
        int color = colorWithOpacity(context.contentColor(), canvas.opacity());
        if ((color >>> 24) == 0) return;
        var graphics = canvas.graphics();
        graphics.pose().pushMatrix().translate(context.x(), context.y()).scale(scale, scale);
        try {
            int y = 0;
            for (FormattedCharSequence line : lines) {
                graphics.text(font, line, 0, y, color, shadow);
                y += font.lineHeight;
            }
        } finally {
            graphics.pose().popMatrix();
        }
    }

    private static int colorWithOpacity(int argb, float opacity) {
        return Math.round((argb >>> 24) * opacity) << 24 | (argb & 0xFFFFFF);
    }
}
