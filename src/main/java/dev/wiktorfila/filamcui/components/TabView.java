package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.MotionSpec;
import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.FlexLayout;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.state.State;
import dev.wiktorfila.filamcui.ui.Element;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Tabs with their pages: a {@link Tabs} bar above a content area that slides between pages in the direction of
 * the tab that was chosen, as FilaScope's pages do.
 *
 * <pre>{@code
 * Ui.tabView(List.of(Section.values()), Section::title, section -> switch (section) {
 *     case GENERAL -> generalPage();
 *     case VIDEO -> videoPage();
 * }).grow(1);
 * }</pre>
 *
 * <p>Each page is built the first time it is shown and kept, so its state survives switching tabs. The incoming
 * page slides in from the side of its tab while the outgoing page slides out and fades, on the glide spring;
 * switching again mid-transition redirects it smoothly.
 */
public final class TabView<T> extends Container<TabView<T>> {
    private static final float SHIFT = 34;
    private final FlexLayout column = new FlexLayout(Axis.VERTICAL);
    private final List<T> tabs;
    private final Function<? super T, ? extends Element<?>> pageBuilder;
    private final Map<T, Element<?>> pages = new HashMap<>();
    private final Tabs<T> bar;
    private final PageArea area = new PageArea();
    private final State<T> selected;

    public TabView(List<T> tabs, Function<? super T, String> titles, Function<? super T, ? extends Element<?>> pages) {
        this.tabs = List.copyOf(tabs);
        this.pageBuilder = Objects.requireNonNull(pages);
        this.selected = State.of(this.tabs.getFirst());
        bar = new Tabs<>(this.tabs, titles).bind(selected);
        column.setGap(10);
        addChild(bar);
        addChild(area.grow(1));
        area.show(this.tabs.getFirst());
        watch(selected, area::show);
    }

    /** The tab bar, for aligning or styling it. */
    public Tabs<T> tabs() {
        return bar;
    }

    /** The selected tab, as observable state. Set it to switch tabs in code. */
    public State<T> selection() {
        return selected;
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return column.measure(children(), constraints);
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        column.arrange(children(), x, y, width, height);
    }

    /** Holds the current page and, during a transition, the previous one. */
    private final class PageArea extends Element<PageArea> {
        private final AnimatedFloat position = new AnimatedFloat(0, MotionSpec.INSTANT);
        private T current;

        PageArea() {
            setWantsFrames(true);
        }

        private Element<?> page(T tab) {
            return pages.computeIfAbsent(tab, key -> Objects.requireNonNull(pageBuilder.apply(key)));
        }

        void show(T tab) {
            if (Objects.equals(tab, current)) return;
            current = tab;
            Element<?> page = page(tab);
            if (page.parent() != this) addChild(page);
            int index = tabs.indexOf(tab);
            if (root() == null) position.snapTo(index);
            else {
                position.setSpec(effectiveTheme().motion().glide());
                position.animateTo(index, root());
            }
        }

        @Override
        protected void onFrame() {
            super.onFrame();
            float at = root() != null ? position.value(root()) : tabs.indexOf(current);
            // Each attached page is offset by its distance from the spring's position and faded with it. Pages that
            // have moved fully away detach, keeping their state in the page map for when their tab returns.
            for (int i = children().size() - 1; i >= 0; i--) {
                Element<?> page = children().get(i);
                T tab = tabOf(page);
                float distance = tabs.indexOf(tab) - at;
                boolean isCurrent = Objects.equals(tab, current);
                if (!isCurrent && Math.abs(distance) >= 0.98f && !position.isAnimating()) {
                    removeChild(page);
                    page.translate(0, 0).opacity(1);
                    continue;
                }
                float clamped = Math.clamp(distance, -1, 1);
                page.translate(clamped * SHIFT, 0).opacity(Math.clamp(1 - Math.abs(clamped) * 1.35f, 0, 1));
            }
        }

        private T tabOf(Element<?> page) {
            for (Map.Entry<T, Element<?>> entry : pages.entrySet()) if (entry.getValue() == page) return entry.getKey();
            return current;
        }

        @Override
        protected boolean clipsChildren() {
            return true;
        }

        @Override
        protected Size measureContent(Constraints constraints) {
            Size size = page(current).measure(constraints);
            return constraints.clamp(size.width(), size.height());
        }

        @Override
        protected void arrangeContent(float x, float y, float width, float height) {
            for (Element<?> page : children()) {
                page.measure(Constraints.tight(width, height));
                page.place(x, y, width, height);
            }
        }
    }
}
