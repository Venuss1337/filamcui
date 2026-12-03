package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.FlexLayout;
import dev.wiktorfila.filamcui.layout.Justify;
import dev.wiktorfila.filamcui.layout.Size;

/**
 * A row or column: children flow along one axis with a gap, growing, shrinking and wrapping as configured. Create
 * one with {@code Ui.row(...)} or {@code Ui.column(...)}.
 *
 * <ul>
 *   <li>{@link #gap}: space between children.</li>
 *   <li>{@link #justify}: where leftover space goes along the flow.</li>
 *   <li>{@link #align}: how children sit across the flow. Rows centre them by default, columns stretch them.</li>
 *   <li>{@link #wrap}: start new lines when children do not fit; {@link #lineGap} separates lines.</li>
 * </ul>
 *
 * <p>Children control their own share with {@code grow}, {@code shrink}, {@code basis} and {@code alignSelf}. The
 * algorithm is described in {@link FlexLayout}.
 */
public final class Flex extends Container<Flex> {
    private final FlexLayout layout;

    public Flex(Axis axis) {
        layout = new FlexLayout(axis);
    }

    public Axis axis() {
        return layout.axis();
    }

    public Flex gap(float units) {
        layout.setGap(units);
        markLayoutDirty();
        return this;
    }

    public Flex justify(Justify value) {
        layout.setJustify(value);
        markLayoutDirty();
        return this;
    }

    /** Cross-axis alignment of every child that does not set {@code alignSelf}. */
    public Flex align(Align value) {
        layout.setAlignItems(value);
        markLayoutDirty();
        return this;
    }

    public Flex wrap(boolean value) {
        layout.setWrap(value);
        markLayoutDirty();
        return this;
    }

    /** Space between wrapped lines. */
    public Flex lineGap(float units) {
        layout.setCrossGap(units);
        markLayoutDirty();
        return this;
    }

    /** How wrapped lines share leftover cross-axis space. */
    public Flex alignLines(Justify value) {
        layout.setAlignContent(value);
        markLayoutDirty();
        return this;
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return layout.measure(children(), constraints);
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        layout.arrange(children(), x, y, width, height);
    }

    @Override
    protected float contentBaseline() {
        // A row takes the baseline of its first child with one, so rows of labels can align with other text.
        for (var child : children()) {
            float baseline = child.baseline();
            if (!Float.isNaN(baseline)) return child.y() - layoutProperties().padding().top() + baseline;
        }
        return Float.NaN;
    }
}
