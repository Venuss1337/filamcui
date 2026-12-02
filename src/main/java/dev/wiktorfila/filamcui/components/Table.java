package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.FlexLayout;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.layout.Track;
import dev.wiktorfila.filamcui.render.Canvas;
import dev.wiktorfila.filamcui.state.Observable;
import dev.wiktorfila.filamcui.state.State;
import dev.wiktorfila.filamcui.style.InteractionState;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.Style;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.text.TextBlock;
import dev.wiktorfila.filamcui.text.TextStyle;
import dev.wiktorfila.filamcui.ui.CursorKind;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icons;
import dev.wiktorfila.filamcui.ui.PaintContext;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import dev.wiktorfila.filamcui.ui.StylePart;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Rows of items in aligned columns, with sortable headers. The body is a virtualized {@link ListView}, so large
 * tables stay cheap.
 *
 * <pre>{@code
 * Ui.table(players)
 *     .column(Table.Column.text("Player", Player::name).width(Track.flex(1)).sortBy(Comparator.comparing(Player::name)))
 *     .column(Table.Column.text("Ping", p -> p.ping() + " ms").width(Track.fixed(48)).alignRight()
 *         .sortBy(Comparator.comparingInt(Player::ping)))
 *     .column(Table.Column.element("Status", p -> badge(p.status())).width(Track.fixed(60)))
 *     .selectable()
 *     .grow(1);
 * }</pre>
 *
 * <ul>
 *   <li><b>Columns</b> are fixed or flexible tracks; automatic tracks count as {@code flex(1)} here, because
 *   measuring every row's content would defeat virtualization.</li>
 *   <li><b>Text cells</b> are drawn directly and truncated with an ellipsis; <b>element cells</b> hold any
 *   element, such as a badge or a button.</li>
 *   <li><b>Sorting:</b> clicking a sortable header sorts ascending, again descending, a third time restores the
 *   original order. The arrow next to the header shows the direction.</li>
 * </ul>
 */
public final class Table<T> extends Container<Table<T>> {
    /** One column: a title, a width and how to show each item's cell. */
    public static final class Column<T> {
        private final String title;
        private final Function<? super T, String> text;
        private final Function<? super T, ? extends Element<?>> element;
        private Track width = Track.flex(1);
        private Canvas.Align align = Canvas.Align.LEFT;
        private Comparator<? super T> comparator;

        private Column(String title, Function<? super T, String> text, Function<? super T, ? extends Element<?>> element) {
            this.title = Objects.requireNonNull(title);
            this.text = text;
            this.element = element;
        }

        /** A column of text, truncated to fit. */
        public static <T> Column<T> text(String title, Function<? super T, String> text) {
            return new Column<>(title, Objects.requireNonNull(text), null);
        }

        /** A column whose cells are elements built per row. */
        public static <T> Column<T> element(String title, Function<? super T, ? extends Element<?>> element) {
            return new Column<>(title, null, Objects.requireNonNull(element));
        }

        public Column<T> width(Track track) {
            width = Objects.requireNonNull(track);
            return this;
        }

        public Column<T> width(float units) {
            return width(Track.fixed(units));
        }

        /** Right-aligns the header and text cells, as numbers should be. */
        public Column<T> alignRight() {
            align = Canvas.Align.RIGHT;
            return this;
        }

        public Column<T> sortBy(Comparator<? super T> order) {
            comparator = order;
            return this;
        }
    }

    private static final float CELL_PADDING = 6;
    private final List<Column<T>> columns = new ArrayList<>();
    private final Header header = new Header();
    private final ListView<T> body;
    private final FlexLayout layout = new FlexLayout(Axis.VERTICAL);
    private List<T> source = List.of();
    private int sortColumn = -1;
    private boolean ascending = true;
    private float[] columnStarts = new float[0];
    private float[] columnWidths = new float[0];

    public Table(List<T> items) {
        body = new ListView<>(List.<T>of(), item -> new TableRow(item));
        body.grow(1);
        addChild(header);
        addChild(body);
        items(items);
    }

    public Table(Observable<? extends List<T>> items) {
        this(List.of());
        watch(items, this::items);
    }

    public Table<T> column(Column<T> column) {
        columns.add(Objects.requireNonNull(column));
        markLayoutDirty();
        return this;
    }

    public Table<T> items(List<T> items) {
        source = List.copyOf(items);
        applySort();
        return this;
    }

    public Table<T> rowHeight(float units) {
        body.rowHeight(units);
        return this;
    }

    public Table<T> selectable() {
        body.selectable();
        return this;
    }

    public Table<T> bindSelection(State<T> selection) {
        body.bind(selection);
        return this;
    }

    public Table<T> onSelect(Consumer<? super T> listener) {
        body.onChange(listener);
        return this;
    }

    public Table<T> onActivate(Consumer<? super T> listener) {
        body.onActivate(listener);
        return this;
    }

    public Table<T> emptyState(Element<?> element) {
        body.emptyState(element);
        return this;
    }

    /** The body list, for selection and scrolling in code. */
    public ListView<T> list() {
        return body;
    }

    private void applySort() {
        List<T> shown = new ArrayList<>(source);
        if (sortColumn >= 0 && sortColumn < columns.size() && columns.get(sortColumn).comparator != null) {
            Comparator<? super T> order = columns.get(sortColumn).comparator;
            shown.sort(ascending ? order : (a, b) -> order.compare(b, a));
        }
        body.items(shown);
    }

    private void headerClicked(int index) {
        if (columns.get(index).comparator == null) return;
        if (sortColumn != index) {
            sortColumn = index;
            ascending = true;
        } else if (ascending) {
            ascending = false;
        } else {
            sortColumn = -1;
        }
        applySort();
    }

    /** Resolves the column tracks against the table width: fixed tracks first, then flexible shares. */
    private void layoutColumns(float width) {
        int count = columns.size();
        if (columnStarts.length != count) {
            columnStarts = new float[count];
            columnWidths = new float[count];
        }
        float fixed = 0;
        float shares = 0;
        for (Column<T> column : columns) {
            if (column.width.kind() == Track.Kind.FIXED) fixed += column.width.value();
            else shares += column.width.kind() == Track.Kind.FLEX ? column.width.value() : 1;
        }
        float perShare = shares > 0 ? Math.max(0, width - fixed) / shares : 0;
        float x = 0;
        for (int i = 0; i < count; i++) {
            Track track = columns.get(i).width;
            float size = switch (track.kind()) {
                case FIXED -> track.value();
                case FLEX -> Math.max(track.minimum(), perShare * track.value());
                case AUTO -> perShare;
            };
            columnStarts[i] = x;
            columnWidths[i] = size;
            x += size;
        }
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return layout.measure(children(), constraints);
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        layoutColumns(width);
        layout.arrange(children(), x, y, width, height);
    }

    /** The inner width available to a cell's content. */
    private float cellWidth(int column) {
        return Math.max(0, columnWidths[column] - CELL_PADDING * 2);
    }

    /** {@code text} shortened with an ellipsis to fit a column. */
    private String fit(TextStyle font, String text, int column) {
        TextBlock.Line line = TextBlock.singleLine(text, TextBlock.TextMeasurer.of(font), cellWidth(column), true).lines().getFirst();
        return line.ellipsized() ? text.substring(0, line.end()) + TextBlock.ELLIPSIS : text;
    }

    /**
     * Draws already fitted text in a column. {@code tableLeft} is the table's left edge in canvas coordinates, so
     * header and rows line up whatever their own insets.
     */
    private void paintCell(PaintContext context, TextStyle font, String shown, int column, float tableLeft, float top,
                           float height, int color) {
        float cellX = tableLeft + columnStarts[column] + CELL_PADDING;
        Canvas.Align align = columns.get(column).align;
        float anchor = align == Canvas.Align.RIGHT ? cellX + cellWidth(column) : cellX;
        context.text(font, shown, anchor, PaintContext.centeredBaseline(top, height, font), color, align);
    }

    /** The header row: column titles, sortable ones clickable, with a direction arrow. */
    private final class Header extends Element<Header> {
        private final StylePart cell = new StylePart(Slots.TABLE_HEADER);

        @Override
        protected Size measureContent(Constraints constraints) {
            Theme theme = effectiveTheme();
            float height = theme != null ? theme.sizes().controlSmall() + 2 : 14;
            return constraints.clamp(constraints.hasBoundedWidth() ? constraints.maxWidth() : 200, height);
        }

        private int columnAt(float x) {
            for (int i = 0; i < columnStarts.length; i++) {
                if (x >= columnStarts[i] && x < columnStarts[i] + columnWidths[i]) return i;
            }
            return -1;
        }

        @Override
        protected CursorKind cursorKind() {
            int index = columnAt(pointerX());
            return index >= 0 && columns.get(index).comparator != null ? CursorKind.POINTER : null;
        }

        @Override
        protected boolean onPointerDown(PointerEvent event) {
            return event.isPrimary() && columnAt(event.x()) >= 0;
        }

        @Override
        protected void onPointerUp(PointerEvent event, boolean inside) {
            int index = columnAt(event.x());
            if (inside && index >= 0) headerClicked(index);
        }

        @Override
        protected void paint(PaintContext context) {
            Theme theme = context.theme();
            int hoveredColumn = isHovered() ? columnAt(pointerX()) : -1;
            for (int i = 0; i < columns.size(); i++) {
                Column<T> column = columns.get(i);
                int states = 0;
                if (i == hoveredColumn && column.comparator != null) states |= InteractionState.HOVERED.bit();
                if (i == sortColumn) states |= InteractionState.SELECTED.bit();
                Style style = cell.resolve(theme, states);
                TextStyle font = style.fontOr(theme.font(TextRole.LABEL));
                int color = style.foregroundOr(theme.colors().textTertiary());
                String title = fit(font, column.title.toUpperCase(Locale.ROOT), i);
                paintCell(context, font, title, i, context.x(), context.y(), context.height(), color);
                if (i == sortColumn) {
                    float side = 5;
                    float textWidth = font.width(title);
                    float arrowX = column.align == Canvas.Align.RIGHT
                        ? context.x() + columnStarts[i] + columnWidths[i] - CELL_PADDING - textWidth - side - 2
                        : context.x() + columnStarts[i] + CELL_PADDING + textWidth + 2;
                    context.icon(ascending ? Icons.SORT_ASCENDING : Icons.SORT_DESCENDING, arrowX,
                        context.centerY() - side / 2, side, color);
                }
            }
            float line = theme.shape().line();
            context.rectangle(context.x(), context.bottom() - line, context.width(), line, theme.colors().hairline());
        }
    }

    /**
     * One row: text cells painted directly, element cells placed in their columns.
     *
     * <p>The row sits inside the list's row highlight, which insets it by its padding. Column positions are relative
     * to the table, so the row subtracts its own offset ({@code x()}) to line its cells up with the header.
     */
    private final class TableRow extends Element<TableRow> {
        private final T item;
        private final Element<?>[] cells;
        // Fitted cell text, recomputed only when the column widths change.
        private final String[] fitted;
        private float fittedFor = -1;

        TableRow(T item) {
            this.item = item;
            cells = new Element<?>[columns.size()];
            fitted = new String[columns.size()];
            for (int i = 0; i < columns.size(); i++) {
                if (columns.get(i).element != null) {
                    cells[i] = columns.get(i).element.apply(item);
                    addChild(cells[i]);
                }
            }
        }

        @Override
        protected Size measureContent(Constraints constraints) {
            Theme theme = effectiveTheme();
            float height = theme != null ? theme.font(TextRole.BODY).size() * 1.3f : 9;
            return constraints.clamp(constraints.hasBoundedWidth() ? constraints.maxWidth() : 200, height);
        }

        @Override
        protected void arrangeContent(float x, float y, float width, float height) {
            for (int i = 0; i < cells.length; i++) {
                Element<?> cell = cells[i];
                if (cell == null) continue;
                Size size = cell.measure(new Constraints(0, cellWidth(i), 0, height));
                float cellX = columns.get(i).align == Canvas.Align.RIGHT
                    ? columnStarts[i] + columnWidths[i] - CELL_PADDING - size.width()
                    : columnStarts[i] + CELL_PADDING;
                cell.place(cellX - x(), y + (height - size.height()) / 2, size.width(), size.height());
            }
        }

        @Override
        protected void paint(PaintContext context) {
            Theme theme = context.theme();
            TextStyle font = theme.font(TextRole.BODY);
            float tableWidth = columnStarts.length == 0 ? 0 : columnStarts[columnStarts.length - 1] + columnWidths[columnWidths.length - 1];
            if (fittedFor != tableWidth) {
                for (int i = 0; i < columns.size(); i++) {
                    Column<T> column = columns.get(i);
                    String text = column.text != null ? column.text.apply(item) : null;
                    fitted[i] = text == null ? null : fit(font, text, i);
                }
                fittedFor = tableWidth;
            }
            float tableLeft = context.x() - x();
            for (int i = 0; i < columns.size(); i++) {
                if (fitted[i] == null) continue;
                // The first column names the row; the rest are details in the secondary color.
                int color = i == 0 ? context.contentColor() : theme.colors().textSecondary();
                paintCell(context, font, fitted[i], i, tableLeft, context.y(), context.height(), color);
            }
        }
    }
}
