package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.state.Observable;
import dev.wiktorfila.filamcui.style.InteractionState;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.ui.CursorKind;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.KeyPress;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * A scrolling list of rows built from items, for anything from a handful of entries to many thousands.
 *
 * <pre>{@code
 * Ui.list(servers, server -> row(icon(Icons.SERVER), text(server.name()), spacer(), text(server.ping() + " ms")))
 *     .selectable()
 *     .bind(selectedServer)
 *     .onActivate(this::join)
 *     .grow(1);
 * }</pre>
 *
 * <h2>Virtualization</h2>
 * Rows have one fixed height, so the list knows where every row is without building it. Only the rows in view,
 * plus a few beyond each edge, exist as elements; scrolling builds rows as they come into view and discards the
 * rest. A list of ten thousand items costs about as much as one screenful. Give the list a height, or
 * {@code grow(1)} in a column, so it has a viewport.
 *
 * <h2>Items and keys</h2>
 * Pass a list, or an observable list such as {@link dev.wiktorfila.filamcui.state.ListState} to follow changes.
 * Rows are matched to items by {@link #key}, the item itself by default. A row whose item changed but kept its
 * key is rebuilt in place; rows whose keys stayed the same and items are equal are kept, with their state.
 *
 * <h2>Selection</h2>
 * {@link #selectable()} highlights the clicked row and makes the list a value control: {@code bind} and
 * {@code onChange} follow the selected item. Up and Down move the selection while the list is focused; Enter or a
 * double click runs {@link #onActivate}.
 */
public final class ListView<T> extends ValueControl<T, ListView<T>> {
    private final Function<? super T, ? extends Element<?>> rowBuilder;
    private final VirtualColumn column = new VirtualColumn();
    private final ScrollView scroll = new ScrollView(column);
    private List<T> items = List.of();
    private Function<? super T, ?> keyOf = Function.identity();
    private float rowHeight = Float.NaN;
    private boolean selectable;
    private Consumer<? super T> activateListener;
    private Element<?> emptyState;

    public ListView(List<T> items, Function<? super T, ? extends Element<?>> rowBuilder) {
        super(null);
        this.rowBuilder = Objects.requireNonNull(rowBuilder);
        this.items = List.copyOf(items);
        addChild(scroll);
    }

    public ListView(Observable<? extends List<T>> items, Function<? super T, ? extends Element<?>> rowBuilder) {
        this(List.of(), rowBuilder);
        watch(items, this::items);
    }

    /** Replaces the items. Rows whose keys remain keep their state. */
    public ListView<T> items(List<T> next) {
        items = List.copyOf(next);
        column.itemsChanged();
        if (value() != null && !items.contains(value())) commit(null);
        return this;
    }

    public List<T> items() {
        return items;
    }

    /** The identity used to match rows to items across updates. */
    public ListView<T> key(Function<? super T, ?> key) {
        keyOf = Objects.requireNonNull(key);
        return this;
    }

    /** The height of every row in GUI units. The theme's medium control height plus a little air by default. */
    public ListView<T> rowHeight(float units) {
        if (!(units > 0 && Float.isFinite(units))) throw new IllegalArgumentException("Row height must be positive");
        rowHeight = units;
        markLayoutDirty();
        return this;
    }

    public ListView<T> selectable() {
        selectable = true;
        return this;
    }

    /** Runs on double click or Enter on a row. */
    public ListView<T> onActivate(Consumer<? super T> listener) {
        activateListener = listener;
        return this;
    }

    /** Shown instead of the rows when there are no items. */
    public ListView<T> emptyState(Element<?> element) {
        if (emptyState != null) removeChild(emptyState);
        emptyState = element;
        if (element != null) addChild(element);
        return this;
    }

    /** Scrolls so the item is in view. */
    public void reveal(T item) {
        int index = items.indexOf(item);
        if (index < 0) return;
        float top = index * resolvedRowHeight();
        float bottom = top + resolvedRowHeight();
        float offset = scroll.offset();
        float viewport = scroll.height();
        if (top < offset) scroll.scrollTo(top, true);
        else if (bottom > offset + viewport) scroll.scrollTo(bottom - viewport, true);
    }

    float resolvedRowHeight() {
        if (!Float.isNaN(rowHeight)) return rowHeight;
        Theme theme = effectiveTheme();
        return theme != null ? theme.sizes().controlMedium() + 3 : 19;
    }

    @Override
    protected boolean defaultFocusable() {
        return selectable;
    }

    @Override
    protected void valueShown(T value, boolean first) {
        column.selectionChanged();
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        if (items.isEmpty() && emptyState != null) {
            Size empty = emptyState.measure(constraints.loosen());
            return constraints.clamp(empty.width(), Math.max(empty.height(), 60));
        }
        Size size = scroll.measure(constraints);
        return constraints.clamp(size.width(), size.height());
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        boolean empty = items.isEmpty() && emptyState != null;
        scroll.visible(!empty);
        if (emptyState != null) emptyState.visible(empty);
        if (empty) emptyState.place(x, y, width, height);
        else scroll.place(x, y, width, height);
    }

    @Override
    protected boolean onKey(KeyPress key) {
        if (isFocused() && selectable && !items.isEmpty()) {
            int index = items.indexOf(value());
            int next = switch (key.key()) {
                case KeyPress.KEY_DOWN -> Math.min(items.size() - 1, index + 1);
                case KeyPress.KEY_UP -> Math.max(0, index < 0 ? 0 : index - 1);
                case KeyPress.KEY_HOME -> 0;
                case KeyPress.KEY_END -> items.size() - 1;
                default -> -2;
            };
            if (next >= 0) {
                commit(items.get(next));
                reveal(items.get(next));
                return true;
            }
            if (key.isEnter() && value() != null && activateListener != null) {
                activateListener.accept(value());
                return true;
            }
        }
        return super.onKey(key);
    }

    @Override
    protected String narrationRole() {
        return "list";
    }

    @Override
    protected String narrationValue() {
        int index = items.indexOf(value());
        return index < 0 ? items.size() + " items" : "item " + (index + 1) + " of " + items.size();
    }

    /**
     * The scrolled content: as tall as all rows together, but holding row elements only for the visible window.
     * It reads its scroll view's offset each frame and lays out again only when the window moves past a row.
     */
    private final class VirtualColumn extends Element<VirtualColumn> {
        private static final int BUFFER = 3;
        private final Map<Object, Row> built = new HashMap<>();
        private int windowStart = -1;
        private int windowEnd = -1;
        private boolean itemsDirty = true;

        VirtualColumn() {
            setWantsFrames(true);
        }

        void itemsChanged() {
            itemsDirty = true;
            markLayoutDirty();
        }

        void selectionChanged() {
            T selected = value();
            for (Row row : built.values()) row.setSelected(Objects.equals(row.item, selected));
        }

        @Override
        protected Size measureContent(Constraints constraints) {
            float height = items.size() * resolvedRowHeight();
            float width = constraints.hasBoundedWidth() ? constraints.maxWidth() : 160;
            return constraints.clamp(width, height);
        }

        /** The rows that should exist: the visible ones plus a small buffer on each side. */
        private int[] window() {
            float row = resolvedRowHeight();
            float viewport = scroll.height() > 0 ? scroll.height() : 400;
            int start = Math.max(0, (int) Math.floor(scroll.offset() / row) - BUFFER);
            int end = Math.min(items.size(), (int) Math.ceil((scroll.offset() + viewport) / row) + BUFFER);
            return new int[]{start, Math.max(start, end)};
        }

        @Override
        protected void onFrame() {
            super.onFrame();
            int[] window = window();
            if (window[0] != windowStart || window[1] != windowEnd) markLayoutDirty();
        }

        @Override
        protected void arrangeContent(float x, float y, float width, float height) {
            int[] window = window();
            windowStart = window[0];
            windowEnd = window[1];
            float rowHeight = resolvedRowHeight();

            Set<Object> wanted = new HashSet<>();
            for (int i = windowStart; i < windowEnd; i++) wanted.add(keyOf.apply(items.get(i)));
            // Discard rows that left the window or whose items are gone.
            built.entrySet().removeIf(entry -> {
                if (wanted.contains(entry.getKey())) return false;
                removeChild(entry.getValue());
                return true;
            });
            T selected = value();
            for (int i = windowStart; i < windowEnd; i++) {
                T item = items.get(i);
                Object key = keyOf.apply(item);
                Row row = built.get(key);
                if (row == null) {
                    row = new Row(item);
                    built.put(key, row);
                    addChild(row);
                } else if (itemsDirty && !Objects.equals(row.item, item)) {
                    row.rebuild(item);
                }
                row.setSelected(Objects.equals(item, selected));
                row.measure(Constraints.tight(width, rowHeight));
                row.place(x, y + i * rowHeight, width, rowHeight);
            }
            itemsDirty = false;
        }
    }

    /** One row: the built content inside a hover and selection highlight. */
    private final class Row extends Element<Row> {
        private T item;
        private Element<?> content;

        Row(T item) {
            this.item = item;
            content = rowBuilder.apply(item);
            addChild(content);
        }

        void rebuild(T next) {
            item = next;
            removeChild(content);
            content = rowBuilder.apply(next);
            addChild(content);
        }

        void setSelected(boolean selected) {
            setState(InteractionState.SELECTED, selectable && selected);
        }

        @Override
        protected Slot defaultSlot() {
            return Slots.LIST_ITEM;
        }

        @Override
        protected CursorKind cursorKind() {
            return selectable || activateListener != null ? CursorKind.POINTER : null;
        }

        @Override
        protected Size measureContent(Constraints constraints) {
            Size size = super.measureContent(constraints);
            return constraints.clamp(size.width(), size.height());
        }

        @Override
        protected void arrangeContent(float x, float y, float width, float height) {
            // Content fills the row width and is centred vertically.
            Size size = content.measure(new Constraints(width, width, 0, height));
            content.place(x, y + (height - size.height()) / 2, width, size.height());
        }

        @Override
        protected boolean onPointerDown(PointerEvent event) {
            if (!event.isPrimary()) return false;
            if (selectable) commit(item);
            if (event.isDoubleClick() && activateListener != null) activateListener.accept(item);
            return selectable || activateListener != null;
        }
    }
}
