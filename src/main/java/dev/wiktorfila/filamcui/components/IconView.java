package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.style.Tone;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icon;
import dev.wiktorfila.filamcui.ui.PaintContext;
import java.util.Objects;

/**
 * An icon as an element. It takes the theme's icon size unless given one, and the inherited content color unless
 * given a color or tone, so an icon inside a button follows the button's hover color.
 */
public final class IconView extends Element<IconView> {
    private Icon icon;
    private float iconSize = Float.NaN;
    private Integer color;
    private Tone tone;
    private enum ColorRole { INHERIT, SECONDARY, TERTIARY }

    private ColorRole role = ColorRole.INHERIT;

    public IconView(Icon icon) {
        this.icon = Objects.requireNonNull(icon);
        shrink(0);
    }

    public IconView icon(Icon next) {
        icon = Objects.requireNonNull(next);
        return this;
    }

    public Icon icon() {
        return icon;
    }

    /** Side of the icon's square in GUI units. */
    public IconView iconSize(float units) {
        iconSize = units;
        markLayoutDirty();
        return this;
    }

    public IconView color(int argb) {
        color = argb;
        return this;
    }

    public IconView tone(Tone value) {
        tone = value;
        return this;
    }

    /** The theme's secondary text color. */
    public IconView secondary() {
        role = ColorRole.SECONDARY;
        return this;
    }

    /** The theme's tertiary text color, for decorative icons. */
    public IconView tertiary() {
        role = ColorRole.TERTIARY;
        return this;
    }

    private float resolvedSize() {
        if (!Float.isNaN(iconSize)) return iconSize;
        Theme theme = effectiveTheme();
        return theme != null ? theme.sizes().icon() : 7;
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        float side = resolvedSize();
        return constraints.clamp(side, side);
    }

    @Override
    protected void paint(PaintContext context) {
        super.paint(context);
        var padding = layoutProperties().padding();
        float side = Math.min(context.width() - padding.horizontal(), context.height() - padding.vertical());
        float x = context.x() + padding.left() + (context.width() - padding.horizontal() - side) / 2;
        float y = context.y() + padding.top() + (context.height() - padding.vertical() - side) / 2;
        int argb;
        if (color != null) argb = color;
        else if (tone != null) argb = context.theme().colors().tone(tone);
        else if (role == ColorRole.SECONDARY) argb = context.theme().colors().textSecondary();
        else if (role == ColorRole.TERTIARY) argb = context.theme().colors().textTertiary();
        else argb = context.contentColor();
        context.icon(icon, x, y, side, argb);
    }
}
