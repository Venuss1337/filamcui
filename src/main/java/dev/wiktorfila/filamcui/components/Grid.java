package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.GridLayout;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.layout.Track;

/**
 * A two-dimensional grid. Children fill cells in reading order unless placed with {@code cell(column, row)};
 * {@code span(columns, rows)} makes a child cover several cells.
 *
 * <pre>{@code
 * Ui.grid(cards).columns(Track.fixed(80), Track.flex(1)).gap(8)
 * Ui.grid(cards).responsiveColumns(120).gap(8)   // as many columns of at least 120 units as fit
 * }</pre>
 *
 * <p>The sizing rules are described in {@link GridLayout}.
 */
public final class Grid extends Container<Grid> {
    private final GridLayout layout = new GridLayout();

    public Grid columns(Track... tracks) {
        layout.setColumns(tracks);
        markLayoutDirty();
        return this;
    }

    /** {@code count} equal flexible columns. */
    public Grid columns(int count) {
        return columns(Track.equal(count));
    }

    /** As many equal columns of at least {@code minimumWidth} as fit the available width. */
    public Grid responsiveColumns(float minimumWidth) {
        layout.setResponsiveColumns(minimumWidth);
        markLayoutDirty();
        return this;
    }

    public Grid rows(Track... tracks) {
        layout.setRows(tracks);
        markLayoutDirty();
        return this;
    }

    /** The size of rows beyond the explicit ones. Automatic by default. */
    public Grid implicitRows(Track track) {
        layout.setImplicitRow(track);
        markLayoutDirty();
        return this;
    }

    public Grid gap(float units) {
        layout.setColumnGap(units);
        layout.setRowGap(units);
        markLayoutDirty();
        return this;
    }

    public Grid gap(float rowGap, float columnGap) {
        layout.setRowGap(rowGap);
        layout.setColumnGap(columnGap);
        markLayoutDirty();
        return this;
    }

    /** Horizontal alignment of children in their cells. Stretch by default. */
    public Grid justifyItems(Align value) {
        layout.setJustifyItems(value);
        markLayoutDirty();
        return this;
    }

    /** Vertical alignment of children in their cells. Stretch by default. */
    public Grid alignItems(Align value) {
        layout.setAlignItems(value);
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
}
