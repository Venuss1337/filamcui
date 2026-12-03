package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.FlexLayout;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.render.Canvas;
import dev.wiktorfila.filamcui.style.InteractionState;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.style.Tone;
import dev.wiktorfila.filamcui.ui.CursorKind;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icon;
import dev.wiktorfila.filamcui.ui.Icons;
import dev.wiktorfila.filamcui.ui.KeyPress;
import dev.wiktorfila.filamcui.ui.Overlay;
import dev.wiktorfila.filamcui.ui.OverlayPlacement;
import dev.wiktorfila.filamcui.ui.PaintContext;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import dev.wiktorfila.filamcui.ui.UiRoot;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * A list of commands in a popover: dropdown menus, context menus and the option lists of selects.
 *
 * <pre>{@code
 * Menu.create()
 *     .item(Icons.EDIT, "Rename", this::rename)
 *     .item(Icons.COPY, "Duplicate", this::duplicate).shortcut("Ctrl+D")
 *     .separator()
 *     .item(Icons.TRASH, "Delete", this::delete).danger()
 *     .showBelow(moreButton);
 *
 * Menu.contextMenu(row, () -> Menu.create().item("Copy address", this::copy));
 * }</pre>
 *
 * <p>Up and Down move between items, Home and End jump, Enter or Space activates, Escape or a click outside
 * closes. Activating an item closes the menu first, then runs the action, so the action can open a dialog.
 */
public final class Menu {
    private final List<Entry> entries = new ArrayList<>();
    private float minimumWidth = 110;

    /** One entry: an item, a separator or a section label. */
    private static final class Entry {
        final String label;
        final Icon icon;
        final Runnable action;
        final boolean separator;
        final boolean section;
        String shortcut;
        boolean enabled = true;
        boolean checked;
        boolean danger;

        Entry(String label, Icon icon, Runnable action, boolean separator, boolean section) {
            this.label = label;
            this.icon = icon;
            this.action = action;
            this.separator = separator;
            this.section = section;
        }
    }

    private Menu() {}

    public static Menu create() {
        return new Menu();
    }

    public Menu item(String label, Runnable action) {
        return item(null, label, action);
    }

    public Menu item(Icon icon, String label, Runnable action) {
        entries.add(new Entry(Objects.requireNonNull(label), icon, Objects.requireNonNull(action), false, false));
        return this;
    }

    /** Shows a shortcut hint, such as "Ctrl+C", on the last item. The menu does not bind the shortcut. */
    public Menu shortcut(String text) {
        last().shortcut = text;
        return this;
    }

    /** Disables the last item. */
    public Menu disabled() {
        last().enabled = false;
        return this;
    }

    /** Shows a check mark on the last item, for options that are on. */
    public Menu checked(boolean value) {
        last().checked = value;
        return this;
    }

    /** Marks the last item as destructive. */
    public Menu danger() {
        last().danger = true;
        return this;
    }

    public Menu separator() {
        entries.add(new Entry(null, null, null, true, false));
        return this;
    }

    /** A small label that names the following items. */
    public Menu section(String label) {
        entries.add(new Entry(Objects.requireNonNull(label), null, null, false, true));
        return this;
    }

    public Menu minimumWidth(float units) {
        minimumWidth = units;
        return this;
    }

    private Entry last() {
        for (int i = entries.size() - 1; i >= 0; i--) {
            if (!entries.get(i).separator && !entries.get(i).section) return entries.get(i);
        }
        throw new IllegalStateException("Add an item first");
    }

    boolean isEmpty() {
        return entries.isEmpty();
    }

    /** Opens below an element, aligned to its start. */
    public Overlay showBelow(Element<?> anchor) {
        return show(anchor, OverlayPlacement.below(anchor), false);
    }

    /** Opens below an element and at least as wide as it, as a select's option list. */
    public Overlay showAsDropdown(Element<?> anchor) {
        return show(anchor, OverlayPlacement.dropdown(anchor), false);
    }

    /** Opens with its top left at a screen point, as a context menu. */
    public Overlay showAt(UiRoot root, float x, float y) {
        return open(root, OverlayPlacement.at(x, y), false);
    }

    private Overlay show(Element<?> anchor, OverlayPlacement placement, boolean focusFirst) {
        UiRoot root = Objects.requireNonNull(anchor.root(), "The anchor must be part of a live interface");
        return open(root, placement, focusFirst);
    }

    Overlay open(UiRoot root, OverlayPlacement placement, boolean focusFirst) {
        MenuList list = new MenuList(this);
        Overlay overlay = root.show(list, placement).dismissOnOutsideClick();
        list.overlay = overlay;
        // Focus moves into the menu so the arrow keys work. The ring shows only if the player is using the keyboard,
        // which the focus ring of the element that opened the menu tells us.
        boolean keyboard = focusFirst || keyboardFocus(root);
        MenuRow first = list.firstEnabled();
        if (first != null) root.focus(first, keyboard);
        return overlay;
    }

    private static boolean keyboardFocus(UiRoot root) {
        Element<?> focused = root.focused();
        return focused != null && InteractionState.FOCUSED.in(focused.states());
    }

    /** Opens {@code menu} when {@code target} is right-clicked, at the pointer. */
    public static <E extends Element<E>> E contextMenu(E target, Supplier<Menu> menu) {
        Objects.requireNonNull(menu);
        return target.onRightClick(event -> {
            Menu built = menu.get();
            if (built != null && !built.isEmpty() && target.root() != null) {
                built.showAt(target.root(), event.screenX(), event.screenY());
            }
        });
    }

    /** The popover content: a column of rows. */
    static final class MenuList extends Container<MenuList> {
        private final FlexLayout column = new FlexLayout(Axis.VERTICAL);
        private final float minimumWidth;
        Overlay overlay;

        MenuList(Menu menu) {
            minimumWidth = menu.minimumWidth;
            column.setGap(1);
            for (Entry entry : menu.entries) {
                if (entry.separator) addChild(new MenuSeparator());
                else if (entry.section) addChild(new Text(entry.label).role(TextRole.LABEL).tertiary().margin(4, 6, 2, 6));
                else addChild(new MenuRow(entry, this));
            }
        }

        @Override
        protected Slot defaultSlot() {
            return Slots.POPOVER;
        }

        MenuRow firstEnabled() {
            for (Element<?> child : children()) {
                if (child instanceof MenuRow row && !row.isDisabled()) return row;
            }
            return null;
        }

        private List<MenuRow> enabledRows() {
            List<MenuRow> rows = new ArrayList<>();
            for (Element<?> child : children()) if (child instanceof MenuRow row && !row.isDisabled()) rows.add(row);
            return rows;
        }

        /** Moves focus by {@code step} rows from {@code from}, wrapping around. */
        void moveFocus(MenuRow from, int step) {
            List<MenuRow> rows = enabledRows();
            if (rows.isEmpty() || root() == null) return;
            int next = Math.floorMod(rows.indexOf(from) + step, rows.size());
            root().focus(rows.get(next), true);
        }

        void focusEnd(boolean last) {
            List<MenuRow> rows = enabledRows();
            if (rows.isEmpty() || root() == null) return;
            root().focus(last ? rows.getLast() : rows.getFirst(), true);
        }

        @Override
        protected Size measureContent(Constraints constraints) {
            Size size = column.measure(children(), constraints);
            float width = Math.max(size.width(), Math.min(minimumWidth, constraints.maxWidth()));
            return constraints.clamp(Math.min(width, 260), size.height());
        }

        @Override
        protected void arrangeContent(float x, float y, float width, float height) {
            column.arrange(children(), x, y, width, height);
        }
    }

    private static final class MenuSeparator extends Element<MenuSeparator> {
        @Override
        protected Size measureContent(Constraints constraints) {
            return constraints.clamp(0, 5);
        }

        @Override
        protected void paint(PaintContext context) {
            Theme theme = context.theme();
            context.rectangle(context.x() + 4, context.centerY(), context.width() - 8, theme.shape().line(), theme.colors().hairline());
        }
    }

    /** One command. Focusable, so the keyboard moves through rows. */
    static final class MenuRow extends Element<MenuRow> {
        private final Entry entry;
        private final MenuList list;

        MenuRow(Entry entry, MenuList list) {
            this.entry = entry;
            this.list = list;
            disabled(!entry.enabled);
            setState(InteractionState.CHECKED, entry.checked);
            label(entry.label);
        }

        @Override
        protected Slot defaultSlot() {
            return Slots.MENU_ITEM;
        }

        @Override
        protected boolean defaultFocusable() {
            return true;
        }

        @Override
        protected CursorKind cursorKind() {
            return isDisabled() ? null : CursorKind.POINTER;
        }

        @Override
        protected Size measureContent(Constraints constraints) {
            Theme theme = effectiveTheme();
            if (theme == null) return Size.ZERO;
            var font = theme.font(TextRole.BODY);
            float width = 13 + font.width(entry.label);
            if (entry.shortcut != null) width += 14 + theme.font(TextRole.CAPTION).width(entry.shortcut);
            return constraints.clamp(width, theme.sizes().controlMedium() - 1);
        }

        @Override
        protected boolean onPointerDown(PointerEvent event) {
            return event.isPrimary();
        }

        @Override
        protected void onPointerUp(PointerEvent event, boolean inside) {
            if (inside) activate();
        }

        @Override
        protected boolean onKey(KeyPress key) {
            if (!isFocused()) return false;
            if (key.isActivation()) {
                activate();
                return true;
            }
            switch (key.key()) {
                case KeyPress.KEY_DOWN -> list.moveFocus(this, 1);
                case KeyPress.KEY_UP -> list.moveFocus(this, -1);
                case KeyPress.KEY_HOME -> list.focusEnd(false);
                case KeyPress.KEY_END -> list.focusEnd(true);
                default -> { return false; }
            }
            return true;
        }

        private void activate() {
            if (isDisabled()) return;
            playClickSound();
            if (list.overlay != null) list.overlay.close();
            entry.action.run();
        }

        @Override
        protected String narrationRole() {
            return "menu item";
        }

        @Override
        protected String narrationValue() {
            return entry.checked ? "checked" : null;
        }

        @Override
        protected void paint(PaintContext context) {
            super.paint(context);
            Theme theme = context.theme();
            var font = theme.font(TextRole.BODY);
            float x = context.x() + 4;
            int ink = isDisabled() ? theme.colors().textDisabled()
                : entry.danger ? theme.colors().tone(Tone.DANGER) : context.contentColor();
            float iconSide = 6.5f;
            Icon mark = entry.checked ? Icons.CHECK : entry.icon;
            if (mark != null) {
                context.icon(mark, x, context.centerY() - iconSide / 2, iconSide,
                    entry.checked ? theme.colors().accent() : (isDisabled() ? ink : theme.colors().textSecondary()));
            }
            float baseline = PaintContext.centeredBaseline(context.y(), context.height(), font);
            context.text(font, entry.label, x + 9, baseline, ink);
            if (entry.shortcut != null) {
                var small = theme.font(TextRole.CAPTION);
                context.text(small, entry.shortcut, context.right() - 5, baseline, theme.colors().textTertiary(),
                    Canvas.Align.RIGHT);
            }
        }
    }
}
