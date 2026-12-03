package dev.wiktorfila.filamcui.layout;

import dev.wiktorfila.filamcui.geometry.Insets;
import java.util.List;

/**
 * Places children whose position is {@link Position#ABSOLUTE} inside their parent's border box.
 *
 * <p>On each axis:
 * <ul>
 *   <li>With both offsets set ({@code left} and {@code right}), and no explicit size, the child stretches between
 *   them.</li>
 *   <li>With one offset set, the child sits that far from that edge at its own size.</li>
 *   <li>With neither, the child's {@code anchor} decides: the anchor point of the child lines up with the same
 *   point of the parent. Without an anchor the child sits at the top left.</li>
 * </ul>
 * Margins add to the offsets. Absolute children never change the size of their parent or move their siblings.
 * They are measured against the parent's size, so percentages refer to the whole parent box.
 */
public final class AbsoluteLayout {
    private AbsoluteLayout() {}

    public static void arrange(List<? extends LayoutNode> children, float parentWidth, float parentHeight) {
        for (LayoutNode child : children) {
            LayoutProperties properties = child.layoutProperties();
            if (properties.position() != Position.ABSOLUTE || properties.visibility() == Visibility.GONE) continue;
            place(child, properties, parentWidth, parentHeight);
        }
    }

    /** Places one absolute child inside a parent box of the given size. */
    public static void place(LayoutNode child, float parentWidth, float parentHeight) {
        place(child, child.layoutProperties(), parentWidth, parentHeight);
    }

    private static void place(LayoutNode child, LayoutProperties properties, float parentWidth, float parentHeight) {
        Insets margin = properties.margin();
        Anchor anchor = properties.anchor() != null ? properties.anchor() : Anchor.TOP_LEFT;
        float left = properties.left();
        float right = properties.right();
        float top = properties.top();
        float bottom = properties.bottom();

        float maxWidth = Math.max(0, parentWidth - orZero(left) - orZero(right) - margin.horizontal());
        float maxHeight = Math.max(0, parentHeight - orZero(top) - orZero(bottom) - margin.vertical());
        boolean stretchX = !Float.isNaN(left) && !Float.isNaN(right) && properties.width().isAuto();
        boolean stretchY = !Float.isNaN(top) && !Float.isNaN(bottom) && properties.height().isAuto();

        // Percentages of an absolute child refer to the parent box, which is why the offered maximum is the
        // parent size when not stretching. The child still fits inside it.
        Constraints constraints = new Constraints(
            stretchX ? maxWidth : 0, stretchX ? maxWidth : Math.max(0, parentWidth - margin.horizontal()),
            stretchY ? maxHeight : 0, stretchY ? maxHeight : Math.max(0, parentHeight - margin.vertical()));
        Size size = child.measure(constraints);

        float x;
        if (!Float.isNaN(left)) {
            x = left + margin.left();
        } else if (!Float.isNaN(right)) {
            x = parentWidth - right - margin.right() - size.width();
        } else {
            // The anchor positions the margin box: a corner anchor keeps the full margin from its edges.
            x = margin.left() + (parentWidth - margin.horizontal() - size.width()) * anchor.x();
        }
        float y;
        if (!Float.isNaN(top)) {
            y = top + margin.top();
        } else if (!Float.isNaN(bottom)) {
            y = parentHeight - bottom - margin.bottom() - size.height();
        } else {
            y = margin.top() + (parentHeight - margin.vertical() - size.height()) * anchor.y();
        }
        child.place(x, y, size.width(), size.height());
    }

    private static float orZero(float value) {
        return Float.isNaN(value) ? 0 : value;
    }
}
