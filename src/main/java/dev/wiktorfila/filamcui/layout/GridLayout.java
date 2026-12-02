package dev.wiktorfila.filamcui.layout;

import dev.wiktorfila.filamcui.geometry.Insets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * A two-dimensional grid: a coherent subset of CSS grid for interface layouts.
 *
 * <h2>Columns</h2>
 * Either an explicit list of {@link Track}s, or responsive columns: {@link #setResponsiveColumns(float)} fits as
 * many equal columns of at least the given width as the available width allows, like CSS
 * {@code repeat(auto-fill, minmax(min, 1fr))}.
 *
 * <h2>Rows</h2>
 * Explicit row tracks apply to the first rows. Further rows use the implicit row track, automatic by default.
 *
 * <h2>Placement</h2>
 * Children with an explicit column and row go there first. The rest fill the grid in reading order, skipping
 * occupied cells, like CSS's sparse auto-placement. A child with only a column or only a row is placed in the
 * first free position that matches it. Spans larger than the column count are reduced to it.
 *
 * <h2>Sizing</h2>
 * <ol>
 *   <li>Fixed columns take their size. Automatic columns take the widest single-column item in them. Items that
 *   span several columns enlarge the automatic columns they cover when they do not fit.</li>
 *   <li>Flexible columns share what is left of the available width by their shares, but never go below their
 *   minimum. A grid with flexible columns fills the width it is offered.</li>
 *   <li>Items are measured at the width of their cells. Rows are then sized the same way as columns, using
 *   item heights.</li>
 *   <li>Each item is placed in its cell by its {@code justifySelf} and {@code alignSelf}, or the grid's
 *   {@code justifyItems} and {@code alignItems}. STRETCH, the default, fills the cell.</li>
 * </ol>
 */
public final class GridLayout {
    private Track[] columns = {Track.flex(1)};
    private Track[] rows = new Track[0];
    private Track implicitRow = Track.auto();
    private float responsiveMinimum = Float.NaN;
    private float columnGap;
    private float rowGap;
    private Align justifyItems = Align.STRETCH;
    private Align alignItems = Align.STRETCH;

    public void setColumns(Track... tracks) {
        if (tracks.length == 0) throw new IllegalArgumentException("A grid needs at least one column");
        columns = tracks.clone();
        responsiveMinimum = Float.NaN;
    }

    /** As many equal columns of at least {@code minimumWidth} as fit. Replaces explicit columns. */
    public void setResponsiveColumns(float minimumWidth) {
        if (!(minimumWidth > 0 && Float.isFinite(minimumWidth))) throw new IllegalArgumentException("Invalid minimum width");
        responsiveMinimum = minimumWidth;
    }

    public void setRows(Track... tracks) { rows = tracks.clone(); }
    public void setImplicitRow(Track track) { implicitRow = Objects.requireNonNull(track); }

    public void setColumnGap(float gap) {
        if (!(gap >= 0 && Float.isFinite(gap))) throw new IllegalArgumentException("Invalid gap");
        columnGap = gap;
    }

    public void setRowGap(float gap) {
        if (!(gap >= 0 && Float.isFinite(gap))) throw new IllegalArgumentException("Invalid gap");
        rowGap = gap;
    }

    public void setJustifyItems(Align value) { justifyItems = Objects.requireNonNull(value); }
    public void setAlignItems(Align value) { alignItems = Objects.requireNonNull(value); }

    public float columnGap() { return columnGap; }
    public float rowGap() { return rowGap; }

    /** The number of columns this grid would use for the given available width. */
    public int columnCount(float availableWidth) {
        if (Float.isNaN(responsiveMinimum)) return columns.length;
        if (!Float.isFinite(availableWidth)) return 1;
        return Math.max(1, (int) Math.floor((availableWidth + columnGap) / (responsiveMinimum + columnGap)));
    }

    public Size measure(List<? extends LayoutNode> children, Constraints content) {
        return run(children, content, false, 0, 0);
    }

    public void arrange(List<? extends LayoutNode> children, float x, float y, float width, float height) {
        run(children, Constraints.tight(width, height), true, x, y);
    }

    /** One child and its cell range. */
    private static final class Cell {
        LayoutNode node;
        int column;
        int row;
        int columnSpan;
        int rowSpan;
        Insets margin;
        float width;
        float height;
    }

    private Size run(List<? extends LayoutNode> children, Constraints constraints, boolean place, float originX, float originY) {
        float availableWidth = constraints.maxWidth();
        float availableHeight = constraints.maxHeight();
        Track[] columnTracks = resolveColumnTracks(availableWidth);
        int columnCount = columnTracks.length;

        List<Cell> cells = placeCells(children, columnCount);
        int rowCount = rows.length;
        for (Cell cell : cells) rowCount = Math.max(rowCount, cell.row + cell.rowSpan);
        Track[] rowTracks = new Track[rowCount];
        for (int r = 0; r < rowCount; r++) rowTracks[r] = r < rows.length ? rows[r] : implicitRow;

        // Columns: measure items without a width limit to learn their natural widths.
        float[] columnWidths = sizeTracks(columnTracks, columnGap, availableWidth, cells, true);
        // Rows: measure items at their final cell widths.
        for (Cell cell : cells) {
            float cellWidth = span(columnWidths, cell.column, cell.columnSpan, columnGap);
            Align horizontal = horizontalAlign(cell.node);
            float innerWidth = Math.max(0, cellWidth - cell.margin.horizontal());
            Constraints widthConstraints = horizontal == Align.STRETCH && cell.node.layoutProperties().width().isAuto()
                ? new Constraints(innerWidth, innerWidth, 0, Constraints.INFINITE)
                : new Constraints(0, innerWidth, 0, Constraints.INFINITE);
            Size size = cell.node.measure(widthConstraints);
            cell.width = size.width();
            cell.height = size.height();
        }
        float[] rowHeights = sizeTracks(rowTracks, rowGap, availableHeight, cells, false);

        float contentWidth = sum(columnWidths) + columnGap * Math.max(0, columnCount - 1);
        float contentHeight = sum(rowHeights) + rowGap * Math.max(0, rowCount - 1);

        if (place) {
            float[] columnStarts = starts(columnWidths, columnGap);
            float[] rowStarts = starts(rowHeights, rowGap);
            for (Cell cell : cells) {
                placeCell(cell, columnWidths, rowHeights, columnStarts, rowStarts, originX, originY);
            }
        }
        return constraints.clamp(contentWidth, contentHeight);
    }

    private Track[] resolveColumnTracks(float availableWidth) {
        if (Float.isNaN(responsiveMinimum)) return columns;
        Track[] tracks = new Track[columnCount(availableWidth)];
        Arrays.fill(tracks, Track.flex(1, Float.isFinite(availableWidth) ? 0 : responsiveMinimum));
        return tracks;
    }

    private List<Cell> placeCells(List<? extends LayoutNode> children, int columnCount) {
        List<Cell> cells = new ArrayList<>();
        List<boolean[]> occupied = new ArrayList<>();

        // Explicitly placed children first, so automatic placement flows around them.
        for (LayoutNode child : children) {
            LayoutProperties properties = child.layoutProperties();
            if (!properties.inFlow() || properties.gridColumn() < 0 || properties.gridRow() < 0) continue;
            Cell cell = newCell(child, columnCount);
            cell.column = Math.min(properties.gridColumn(), columnCount - cell.columnSpan);
            cell.row = properties.gridRow();
            occupy(occupied, cell, columnCount);
            cells.add(cell);
        }

        int cursorRow = 0;
        int cursorColumn = 0;
        for (LayoutNode child : children) {
            LayoutProperties properties = child.layoutProperties();
            if (!properties.inFlow() || properties.gridColumn() >= 0 && properties.gridRow() >= 0) continue;
            Cell cell = newCell(child, columnCount);
            if (properties.gridColumn() >= 0) {
                cell.column = Math.min(properties.gridColumn(), columnCount - cell.columnSpan);
                cell.row = 0;
                while (!fits(occupied, cell.row, cell.column, cell, columnCount)) cell.row++;
            } else if (properties.gridRow() >= 0) {
                cell.row = properties.gridRow();
                cell.column = 0;
                while (!fits(occupied, cell.row, cell.column, cell, columnCount)) {
                    cell.column++;
                    if (cell.column + cell.columnSpan > columnCount) {
                        // The requested row is full. Continue on the following rows rather than overflowing.
                        cell.column = 0;
                        cell.row++;
                    }
                }
            } else {
                int row = cursorRow;
                int column = cursorColumn;
                while (!fits(occupied, row, column, cell, columnCount)) {
                    column++;
                    if (column + cell.columnSpan > columnCount) {
                        column = 0;
                        row++;
                    }
                }
                cell.row = row;
                cell.column = column;
                cursorRow = row;
                cursorColumn = column + cell.columnSpan;
                if (cursorColumn >= columnCount) {
                    cursorColumn = 0;
                    cursorRow++;
                }
            }
            occupy(occupied, cell, columnCount);
            cells.add(cell);
        }
        return cells;
    }

    private static Cell newCell(LayoutNode child, int columnCount) {
        LayoutProperties properties = child.layoutProperties();
        Cell cell = new Cell();
        cell.node = child;
        cell.columnSpan = Math.min(properties.columnSpan(), columnCount);
        cell.rowSpan = properties.rowSpan();
        cell.margin = properties.margin();
        return cell;
    }

    private static boolean fits(List<boolean[]> occupied, int row, int column, Cell cell, int columnCount) {
        if (column + cell.columnSpan > columnCount) return false;
        for (int r = row; r < row + cell.rowSpan; r++) {
            if (r >= occupied.size()) continue;
            boolean[] cells = occupied.get(r);
            for (int c = column; c < column + cell.columnSpan; c++) {
                if (cells[c]) return false;
            }
        }
        return true;
    }

    private static void occupy(List<boolean[]> occupied, Cell cell, int columnCount) {
        for (int r = cell.row; r < cell.row + cell.rowSpan; r++) {
            while (occupied.size() <= r) occupied.add(new boolean[columnCount]);
            for (int c = cell.column; c < cell.column + cell.columnSpan; c++) occupied.get(r)[c] = true;
        }
    }

    /**
     * Sizes one axis. For columns, items are measured here without a width limit. For rows, the item heights
     * measured at final widths are used.
     */
    private float[] sizeTracks(Track[] tracks, float trackGap, float available, List<Cell> cells, boolean horizontal) {
        int count = tracks.length;
        float[] sizes = new float[count];
        boolean bounded = Float.isFinite(available);
        for (int i = 0; i < count; i++) {
            Track track = tracks[i];
            sizes[i] = switch (track.kind()) {
                case FIXED -> track.value();
                case AUTO -> 0;
                case FLEX -> track.minimum();
            };
        }

        // Automatic tracks, and flexible tracks of an unlimited axis, grow to fit their single-track items.
        for (Cell cell : cells) {
            int index = horizontal ? cell.column : cell.row;
            int itemSpan = horizontal ? cell.columnSpan : cell.rowSpan;
            if (itemSpan != 1 || !contentSized(tracks[index], bounded)) continue;
            sizes[index] = Math.max(sizes[index], naturalSize(cell, horizontal));
        }
        // Spanning items enlarge the content-sized tracks they cover, equally, when they do not fit.
        for (Cell cell : cells) {
            int first = horizontal ? cell.column : cell.row;
            int itemSpan = horizontal ? cell.columnSpan : cell.rowSpan;
            if (itemSpan == 1) continue;
            float needed = naturalSize(cell, horizontal);
            float current = span(sizes, first, itemSpan, trackGap);
            int growable = 0;
            for (int i = first; i < first + itemSpan; i++) if (contentSized(tracks[i], bounded)) growable++;
            if (needed > current && growable > 0) {
                float extra = (needed - current) / growable;
                for (int i = first; i < first + itemSpan; i++) if (contentSized(tracks[i], bounded)) sizes[i] += extra;
            }
        }

        if (bounded) {
            float flexShares = 0;
            float used = trackGap * Math.max(0, count - 1);
            for (int i = 0; i < count; i++) {
                if (tracks[i].kind() == Track.Kind.FLEX) flexShares += tracks[i].value();
                else used += sizes[i];
            }
            if (flexShares > 0) {
                // Tracks whose minimum exceeds their share are fixed at the minimum, and the rest is shared again.
                boolean[] atMinimum = new boolean[count];
                for (int iteration = 0; iteration < count; iteration++) {
                    float remaining = available - used;
                    float shares = 0;
                    for (int i = 0; i < count; i++) {
                        if (tracks[i].kind() == Track.Kind.FLEX && !atMinimum[i]) shares += tracks[i].value();
                        else if (tracks[i].kind() == Track.Kind.FLEX) remaining -= sizes[i];
                    }
                    if (shares == 0) break;
                    float perShare = Math.max(0, remaining) / shares;
                    boolean changed = false;
                    for (int i = 0; i < count; i++) {
                        if (tracks[i].kind() != Track.Kind.FLEX || atMinimum[i]) continue;
                        float size = perShare * tracks[i].value();
                        if (size < tracks[i].minimum()) {
                            sizes[i] = tracks[i].minimum();
                            atMinimum[i] = true;
                            changed = true;
                        } else {
                            sizes[i] = size;
                        }
                    }
                    if (!changed) break;
                }
            }
        }
        return sizes;
    }

    private static boolean contentSized(Track track, boolean bounded) {
        return track.kind() == Track.Kind.AUTO || track.kind() == Track.Kind.FLEX && !bounded;
    }

    private static float naturalSize(Cell cell, boolean horizontal) {
        if (horizontal) {
            Size size = cell.node.measure(Constraints.UNBOUNDED);
            return size.width() + cell.margin.horizontal();
        }
        return cell.height + cell.margin.vertical();
    }

    private void placeCell(Cell cell, float[] columnWidths, float[] rowHeights, float[] columnStarts, float[] rowStarts,
                           float originX, float originY) {
        float cellX = columnStarts[cell.column];
        float cellY = rowStarts[cell.row];
        float cellWidth = span(columnWidths, cell.column, cell.columnSpan, columnGap) - cell.margin.horizontal();
        float cellHeight = span(rowHeights, cell.row, cell.rowSpan, rowGap) - cell.margin.vertical();
        cellWidth = Math.max(0, cellWidth);
        cellHeight = Math.max(0, cellHeight);

        LayoutProperties properties = cell.node.layoutProperties();
        Align horizontal = horizontalAlign(cell.node);
        Align vertical = properties.alignSelf() != null ? properties.alignSelf() : alignItems;
        boolean stretchWidth = horizontal == Align.STRETCH && properties.width().isAuto();
        boolean stretchHeight = vertical == Align.STRETCH && properties.height().isAuto();

        float width = stretchWidth ? cellWidth : Math.min(cell.width, cellWidth);
        Constraints finalConstraints = new Constraints(
            stretchWidth ? cellWidth : 0, stretchWidth ? cellWidth : Math.max(width, 0),
            stretchHeight ? cellHeight : 0, stretchHeight ? cellHeight : Math.max(cellHeight, 0));
        Size size = cell.node.measure(finalConstraints);
        float x = cellX + cell.margin.left() + horizontal.offset(cellWidth, size.width());
        float y = cellY + cell.margin.top() + vertical.offset(cellHeight, size.height());
        cell.node.place(originX + x, originY + y, size.width(), size.height());
    }

    private Align horizontalAlign(LayoutNode node) {
        Align self = node.layoutProperties().justifySelf();
        return self != null ? self : justifyItems;
    }

    private static float span(float[] sizes, int first, int count, float gap) {
        float total = 0;
        for (int i = first; i < first + count && i < sizes.length; i++) total += sizes[i];
        return total + gap * Math.max(0, count - 1);
    }

    private static float[] starts(float[] sizes, float gap) {
        float[] starts = new float[sizes.length];
        float position = 0;
        for (int i = 0; i < sizes.length; i++) {
            starts[i] = position;
            position += sizes[i] + gap;
        }
        return starts;
    }

    private static float sum(float[] values) {
        float total = 0;
        for (float value : values) total += value;
        return total;
    }
}
