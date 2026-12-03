package dev.wiktorfila.filamcui.layout;

import dev.wiktorfila.filamcui.geometry.Insets;
import java.util.ArrayList;
import java.util.List;

/**
 * A minimal layout node for tests. It sizes its content like an element: either a fixed intrinsic size, text that
 * wraps into lines of a given height, or children arranged by a flex, grid or stack layout.
 */
final class TestNode implements LayoutNode {
    final LayoutProperties properties = new LayoutProperties();
    final List<TestNode> children = new ArrayList<>();
    float intrinsicWidth;
    float intrinsicHeight;
    /** When positive, the node behaves like wrapping text: this many units of text in lines of intrinsicHeight. */
    float textLength;
    float baselineOffset = Float.NaN;
    boolean keepsContentHeight;
    FlexLayout flex;
    GridLayout grid;
    StackLayout stack;
    float x, y, width, height;
    int measureCount;

    static TestNode box(float width, float height) {
        TestNode node = new TestNode();
        node.intrinsicWidth = width;
        node.intrinsicHeight = height;
        return node;
    }

    static TestNode text(float length, float lineHeight) {
        TestNode node = new TestNode();
        node.textLength = length;
        node.intrinsicHeight = lineHeight;
        node.keepsContentHeight = true;
        return node;
    }

    static TestNode row(TestNode... children) {
        TestNode node = new TestNode();
        node.flex = new FlexLayout(Axis.HORIZONTAL);
        node.children.addAll(List.of(children));
        return node;
    }

    static TestNode column(TestNode... children) {
        TestNode node = new TestNode();
        node.flex = new FlexLayout(Axis.VERTICAL);
        node.children.addAll(List.of(children));
        return node;
    }

    static TestNode grid(TestNode... children) {
        TestNode node = new TestNode();
        node.grid = new GridLayout();
        node.children.addAll(List.of(children));
        return node;
    }

    @Override
    public LayoutProperties layoutProperties() {
        return properties;
    }

    @Override
    public Size measure(Constraints constraints) {
        measureCount++;
        Constraints own = BoxSizing.ownConstraints(properties, constraints);
        Constraints content = BoxSizing.contentConstraints(own, properties.padding());
        Size contentSize;
        if (flex != null) {
            contentSize = flex.measure(children, content);
        } else if (grid != null) {
            contentSize = grid.measure(children, content);
        } else if (stack != null) {
            contentSize = stack.measure(children, content);
        } else if (textLength > 0) {
            float available = content.maxWidth();
            float lineWidth = Math.min(textLength, available);
            int lines = lineWidth <= 0 ? 1 : (int) Math.ceil(textLength / lineWidth - 1e-4f);
            contentSize = content.clamp(lineWidth, lines * intrinsicHeight);
        } else {
            contentSize = content.clamp(intrinsicWidth, intrinsicHeight);
        }
        return BoxSizing.finish(properties, own, contentSize);
    }

    @Override
    public boolean keepsContentHeight() {
        return keepsContentHeight;
    }

    @Override
    public float baseline() {
        return baselineOffset;
    }

    @Override
    public void place(float x, float y, float width, float height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        var padding = properties.padding();
        float innerX = padding.left();
        float innerY = padding.top();
        float innerWidth = Math.max(0, width - padding.horizontal());
        float innerHeight = Math.max(0, height - padding.vertical());
        if (flex != null) flex.arrange(children, innerX, innerY, innerWidth, innerHeight);
        if (grid != null) grid.arrange(children, innerX, innerY, innerWidth, innerHeight);
        if (stack != null) stack.arrange(children, innerX, innerY, innerWidth, innerHeight);
        AbsoluteLayout.arrange(children, width, height);
    }

    /** Lays out this node as a root with exactly the given size. */
    TestNode layout(float width, float height) {
        Size size = measure(Constraints.tight(width, height));
        place(0, 0, size.width(), size.height());
        return this;
    }

    /** Lays out this node as a root that may take up to the given size. */
    TestNode layoutLoose(float maxWidth, float maxHeight) {
        Size size = measure(Constraints.loose(maxWidth, maxHeight));
        place(0, 0, size.width(), size.height());
        return this;
    }

    TestNode grow(float value) {
        properties.setGrow(value);
        return this;
    }

    TestNode shrink(float value) {
        properties.setShrink(value);
        return this;
    }

    TestNode margin(float top, float right, float bottom, float left) {
        properties.setMargin(Insets.of(top, right, bottom, left));
        return this;
    }
}
