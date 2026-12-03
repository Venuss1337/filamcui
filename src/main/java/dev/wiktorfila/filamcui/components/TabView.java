package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.FlexLayout;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.state.State;
import dev.wiktorfila.filamcui.ui.Element;
import java.util.List;
import java.util.function.Function;

/**
 * Tabs with their pages: a {@link Tabs} bar above a {@link PageSwitcher}, which slides between pages in the
 * direction of the tab that was chosen, as FilaScope's pages do.
 *
 * <pre>{@code
 * Ui.tabView(List.of(Section.values()), Section::title, section -> switch (section) {
 *     case GENERAL -> generalPage();
 *     case VIDEO -> videoPage();
 * }).grow(1);
 * }</pre>
 *
 * <p>Each page is built the first time it is shown and kept, so its state survives switching tabs.
 */
public final class TabView<T> extends Container<TabView<T>> {
    private final FlexLayout column = new FlexLayout(Axis.VERTICAL);
    private final Tabs<T> bar;
    private final State<T> selected;

    public TabView(List<T> tabs, Function<? super T, String> titles, Function<? super T, ? extends Element<?>> pages) {
        if (tabs.isEmpty()) throw new IllegalArgumentException("Add at least one tab");
        selected = State.of(tabs.getFirst());
        bar = new Tabs<>(tabs, titles).bind(selected);
        column.setGap(10);
        addChild(bar);
        addChild(new PageSwitcher<>(tabs, selected, pages).grow(1));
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
}
