package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.MotionSpec;
import dev.wiktorfila.filamcui.geometry.Rect;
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
import dev.wiktorfila.filamcui.ui.CursorKind;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icon;
import dev.wiktorfila.filamcui.ui.KeyPress;
import dev.wiktorfila.filamcui.ui.PaintContext;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import dev.wiktorfila.filamcui.ui.StylePart;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Vertical navigation for applications with many pages: items with icons, grouped under section labels, and one
 * selection indicator that glides to the current item.
 *
 * <pre>{@code
 * Sidebar<Page> nav = new Sidebar<Page>()
 *     .section("General")
 *     .item(Page.OVERVIEW, Icons.HOME, "Overview")
 *     .item(Page.AUDIO, Icons.BELL, "Audio")
 *     .section("Advanced")
 *     .item(Page.KEYS, Icons.KEYBOARD, "Controls")
 *     .bind(currentPage);
 * }</pre>
 *
 * <p>Up and Down move the selection while the sidebar is focused. An item can show a live badge, such as a count.
 */
public final class Sidebar<T> extends ValueControl<T, Sidebar<T>> {
    private final FlexLayout column = new FlexLayout(Axis.VERTICAL);
    private final List<NavItem> items = new ArrayList<>();
    private final StylePart indicator = new StylePart(Slots.NAV_INDICATOR);
    private final AnimatedFloat indicatorTop = new AnimatedFloat(0, MotionSpec.INSTANT);
    private final AnimatedFloat indicatorHeight = new AnimatedFloat(0, MotionSpec.INSTANT);
    private boolean indicatorPlaced;

    public Sidebar() {
        super(null);
        column.setGap(1);
        // A sidebar keeps its width when the page beside it has wide content; the page wraps instead.
        shrink(0);
    }

    public Sidebar<T> section(String label) {
        Text text = new Text(label.toUpperCase(Locale.ROOT)).role(TextRole.LABEL).tertiary();
        text.margin(items.isEmpty() ? 0 : 8, 8, 3, 8);
        addChild(text);
        return this;
    }

    public Sidebar<T> item(T value, Icon icon, String label) {
        return item(value, icon, label, null);
    }

    /** An item with a live badge, such as an unread count. Null or empty text hides it. */
    public Sidebar<T> item(T value, Icon icon, String label, Supplier<String> badge) {
        NavItem item = new NavItem(value, icon, label, badge);
        items.add(item);
        addChild(item);
        if (value() == null) value(value);
        return this;
    }

    @Override
    protected void valueShown(T value, boolean first) {
        for (NavItem item : items) item.setSelected(Objects.equals(item.value, value));
        if (first) indicatorPlaced = false;
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return column.measure(children(), constraints);
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        column.arrange(children(), x, y, width, height);
    }

    @Override
    protected boolean onKey(KeyPress key) {
        if (isFocused() && (key.isUp() || key.isDown()) && !items.isEmpty()) {
            int index = 0;
            for (int i = 0; i < items.size(); i++) if (Objects.equals(items.get(i).value, value())) index = i;
            int next = Math.clamp(index + (key.isUp() ? -1 : 1), 0, items.size() - 1);
            commit(items.get(next).value);
            return true;
        }
        return super.onKey(key);
    }

    @Override
    protected String narrationRole() {
        return "navigation";
    }

    @Override
    protected void paint(PaintContext context) {
        super.paint(context);
        NavItem selected = null;
        for (NavItem item : items) if (Objects.equals(item.value, value())) selected = item;
        if (selected == null) return;
        Theme theme = context.theme();
        float targetTop = selected.y();
        float targetHeight = selected.height();
        if (!indicatorPlaced) {
            indicatorTop.snapTo(targetTop);
            indicatorHeight.snapTo(targetHeight);
            indicatorPlaced = true;
        } else {
            indicatorTop.setSpec(theme.motion().glide());
            indicatorHeight.setSpec(theme.motion().glide());
            indicatorTop.animateTo(targetTop, context);
            indicatorHeight.animateTo(targetHeight, context);
        }
        indicator.update(theme, 0, context);
        indicator.paintBox(context, new Rect(context.x() + selected.x(), context.y() + indicatorTop.value(context),
            selected.width(), Math.max(0, indicatorHeight.value(context))));
    }

    /** One destination: icon, label and optional badge. */
    private final class NavItem extends Element<NavItem> {
        private final T value;
        private final Icon icon;
        private final String label;
        private final Supplier<String> badge;

        NavItem(T value, Icon icon, String label, Supplier<String> badge) {
            this.value = value;
            this.icon = icon;
            this.label = Objects.requireNonNull(label);
            this.badge = badge;
            label(label);
        }

        void setSelected(boolean selected) {
            setState(InteractionState.SELECTED, selected);
        }

        @Override
        protected Slot defaultSlot() {
            return Slots.NAV_ITEM;
        }

        @Override
        protected CursorKind cursorKind() {
            return isDisabled() ? null : CursorKind.POINTER;
        }

        @Override
        protected Size measureContent(Constraints constraints) {
            Theme theme = effectiveTheme();
            if (theme == null) return Size.ZERO;
            float width = (icon != null ? theme.sizes().icon() + 6 : 0) + theme.font(TextRole.BODY_STRONG).width(label);
            float height = theme.sizes().controlMedium() + 1 - layoutProperties().padding().vertical();
            return constraints.clamp(width, Math.max(0, height));
        }

        @Override
        protected boolean onPointerDown(PointerEvent event) {
            return event.isPrimary();
        }

        @Override
        protected void onPointerUp(PointerEvent event, boolean inside) {
            if (inside && !isDisabled()) {
                playClickSound();
                commit(value);
            }
        }

        @Override
        protected void paint(PaintContext context) {
            // The shared indicator marks the selection, so a selected item paints no box of its own.
            if (!InteractionState.SELECTED.in(context.states())) super.paint(context);
            else mainStyle().update(context, context.states());
            Theme theme = context.theme();
            var padding = layoutProperties().padding();
            float x = context.x() + padding.left();
            int ink = mainStyle().foreground(context, context.contentColor());
            if (icon != null) {
                float side = theme.sizes().icon();
                context.icon(icon, x, context.centerY() - side / 2, side, ink);
                x += side + 6;
            }
            var font = mainStyle().font(theme.font(TextRole.BODY_STRONG));
            context.text(font, label, x, PaintContext.centeredBaseline(context.y(), context.height(), font), ink);
            String count = badge != null ? badge.get() : null;
            if (count != null && !count.isEmpty()) {
                var small = theme.font(TextRole.CAPTION_STRONG);
                float width = Math.max(small.size() * 1.25f, small.width(count) + 7);
                float height = small.size() * 1.6f;
                float left = context.right() - padding.right() - width;
                context.roundedRectangle(left, context.centerY() - height / 2, width, height, height / 2, theme.colors().accentSoft());
                context.text(small, count, left + width / 2, PaintContext.centeredBaseline(context.centerY() - height / 2, height, small),
                    theme.colors().text(), Canvas.Align.CENTER);
            }
        }
    }
}
