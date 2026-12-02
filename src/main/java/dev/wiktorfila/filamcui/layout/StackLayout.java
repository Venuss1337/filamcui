package dev.wiktorfila.filamcui.layout;

import java.util.List;
import java.util.Objects;

/**
 * Layers children on top of each other in the same content box. The container is as large as its largest
 * child. Each child is aligned by its own {@code justifySelf} (horizontal) and {@code alignSelf} (vertical), or by
 * the stack's defaults. Later children are drawn above earlier ones unless a z-index says otherwise.
 *
 * <p>This is also the default layout of a plain element with children, so a background shape and a label can be
 * layered without a dedicated container.
 */
public final class StackLayout {
    private Align horizontal = Align.START;
    private Align vertical = Align.START;

    public void setHorizontal(Align value) { horizontal = Objects.requireNonNull(value); }
    public void setVertical(Align value) { vertical = Objects.requireNonNull(value); }
    public Align horizontal() { return horizontal; }
    public Align vertical() { return vertical; }

    public Size measure(List<? extends LayoutNode> children, Constraints content) {
        float width = 0;
        float height = 0;
        Constraints loose = content.loosen();
        for (LayoutNode child : children) {
            LayoutProperties properties = child.layoutProperties();
            if (!properties.inFlow()) continue;
            Size size = child.measure(loose.deflate(properties.margin()));
            width = Math.max(width, size.width() + properties.margin().horizontal());
            height = Math.max(height, size.height() + properties.margin().vertical());
        }
        return content.clamp(width, height);
    }

    public void arrange(List<? extends LayoutNode> children, float x, float y, float width, float height) {
        for (LayoutNode child : children) {
            LayoutProperties properties = child.layoutProperties();
            if (!properties.inFlow()) continue;
            var margin = properties.margin();
            float innerWidth = Math.max(0, width - margin.horizontal());
            float innerHeight = Math.max(0, height - margin.vertical());
            Align alignX = properties.justifySelf() != null ? properties.justifySelf() : horizontal;
            Align alignY = properties.alignSelf() != null ? properties.alignSelf() : vertical;
            boolean stretchX = alignX == Align.STRETCH && properties.width().isAuto();
            boolean stretchY = alignY == Align.STRETCH && properties.height().isAuto();
            Constraints constraints = new Constraints(stretchX ? innerWidth : 0, innerWidth,
                stretchY ? innerHeight : 0, innerHeight);
            Size size = child.measure(constraints);
            float childX = x + margin.left() + alignX.offset(innerWidth, size.width());
            float childY = y + margin.top() + alignY.offset(innerHeight, size.height());
            child.place(childX, childY, size.width(), size.height());
        }
    }
}
