package dev.wiktorfila.filamcui.layout;

import dev.wiktorfila.filamcui.geometry.Insets;
import java.util.Objects;

/**
 * Every layout setting of one element, in one place.
 *
 * <p>Some settings describe the element's own box (size, padding, aspect ratio). Others are read by the parent's
 * layout: {@code grow}, {@code shrink} and {@code basis} by rows and columns, the grid placement by grids, and
 * the offsets by absolute positioning. An element keeps all of them, so it can be moved between containers
 * without losing its configuration. Settings that the current parent does not use are ignored.
 *
 * <p>Elements expose these settings through fluent methods such as {@code width(120)} and {@code grow(1)}.
 * Changing a property through those methods invalidates the layout; changing this object directly does not.
 */
public final class LayoutProperties {
    // The element's own box.
    private Length width = Length.AUTO;
    private Length height = Length.AUTO;
    private Length minWidth = Length.AUTO;
    private Length minHeight = Length.AUTO;
    private Length maxWidth = Length.AUTO;
    private Length maxHeight = Length.AUTO;
    private float aspectRatio = Float.NaN;
    private Insets padding = Insets.NONE;
    private Insets margin = Insets.NONE;
    private Visibility visibility = Visibility.VISIBLE;

    // Read by rows and columns.
    private float grow = 0;
    private float shrink = 1;
    private Length basis = Length.AUTO;
    private Align alignSelf;

    // Read by grids. Zero-based; -1 means automatic placement.
    private int gridColumn = -1;
    private int gridRow = -1;
    private int columnSpan = 1;
    private int rowSpan = 1;
    private Align justifySelf;

    // Absolute positioning and stacking.
    private Position position = Position.FLOW;
    private float left = Float.NaN;
    private float top = Float.NaN;
    private float right = Float.NaN;
    private float bottom = Float.NaN;
    private Anchor anchor;
    private int zIndex;

    public Length width() { return width; }
    public Length height() { return height; }
    public Length minWidth() { return minWidth; }
    public Length minHeight() { return minHeight; }
    public Length maxWidth() { return maxWidth; }
    public Length maxHeight() { return maxHeight; }

    /** Width divided by height, or NaN for none. */
    public float aspectRatio() { return aspectRatio; }
    public Insets padding() { return padding; }
    public Insets margin() { return margin; }
    public Visibility visibility() { return visibility; }
    public float grow() { return grow; }
    public float shrink() { return shrink; }
    public Length basis() { return basis; }

    /** Null means the container's own alignment applies. */
    public Align alignSelf() { return alignSelf; }
    public int gridColumn() { return gridColumn; }
    public int gridRow() { return gridRow; }
    public int columnSpan() { return columnSpan; }
    public int rowSpan() { return rowSpan; }

    /** Horizontal alignment inside a grid cell or stack. Null means the container's default. */
    public Align justifySelf() { return justifySelf; }
    public Position position() { return position; }

    /** Offsets for absolute positioning. NaN means unset. */
    public float left() { return left; }
    public float top() { return top; }
    public float right() { return right; }
    public float bottom() { return bottom; }

    /** Anchor for absolute positioning when offsets are unset on an axis. Null means the top left. */
    public Anchor anchor() { return anchor; }
    public int zIndex() { return zIndex; }

    public void setWidth(Length value) { width = Objects.requireNonNull(value); }
    public void setHeight(Length value) { height = Objects.requireNonNull(value); }
    public void setMinWidth(Length value) { minWidth = Objects.requireNonNull(value); }
    public void setMinHeight(Length value) { minHeight = Objects.requireNonNull(value); }
    public void setMaxWidth(Length value) { maxWidth = Objects.requireNonNull(value); }
    public void setMaxHeight(Length value) { maxHeight = Objects.requireNonNull(value); }

    public void setAspectRatio(float value) {
        if (!(Float.isNaN(value) || value > 0 && Float.isFinite(value))) {
            throw new IllegalArgumentException("Aspect ratio must be positive");
        }
        aspectRatio = value;
    }

    public void setPadding(Insets value) { padding = Objects.requireNonNull(value); }
    public void setMargin(Insets value) { margin = Objects.requireNonNull(value); }
    public void setVisibility(Visibility value) { visibility = Objects.requireNonNull(value); }

    public void setGrow(float value) {
        if (!(value >= 0 && Float.isFinite(value))) throw new IllegalArgumentException("Grow must be non-negative");
        grow = value;
    }

    public void setShrink(float value) {
        if (!(value >= 0 && Float.isFinite(value))) throw new IllegalArgumentException("Shrink must be non-negative");
        shrink = value;
    }

    public void setBasis(Length value) { basis = Objects.requireNonNull(value); }
    public void setAlignSelf(Align value) { alignSelf = value; }
    public void setJustifySelf(Align value) { justifySelf = value; }

    public void setGridColumn(int column, int span) {
        if (column < -1 || span < 1) throw new IllegalArgumentException("Invalid grid column");
        gridColumn = column;
        columnSpan = span;
    }

    public void setGridRow(int row, int span) {
        if (row < -1 || span < 1) throw new IllegalArgumentException("Invalid grid row");
        gridRow = row;
        rowSpan = span;
    }

    public void setPosition(Position value) { position = Objects.requireNonNull(value); }

    public void setOffsets(float left, float top, float right, float bottom) {
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
    }

    public void setAnchor(Anchor value) { anchor = value; }
    public void setZIndex(int value) { zIndex = value; }

    /** True when the element takes part in its parent's flow, grid or stack. */
    public boolean inFlow() {
        return position == Position.FLOW && visibility != Visibility.GONE;
    }
}
