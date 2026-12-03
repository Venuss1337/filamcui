package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.FlexLayout;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.style.ControlSize;
import dev.wiktorfila.filamcui.ui.Icons;

/**
 * Moves through numbered pages of results. Shows the first and last page, the pages around the current one, and
 * an ellipsis for the gaps, with previous and next buttons. Pages are numbered from 1 for display and from 0 in the
 * value.
 */
public final class Pagination extends ValueControl<Integer, Pagination> {
    private final FlexLayout row = new FlexLayout(Axis.HORIZONTAL);
    private int pages;

    public Pagination(int pages) {
        super(0);
        if (pages < 1) throw new IllegalArgumentException("There must be at least one page");
        this.pages = pages;
        row.setGap(2);
        row.setAlignItems(Align.CENTER);
    }

    public Pagination pages(int count) {
        if (count < 1) throw new IllegalArgumentException("There must be at least one page");
        pages = count;
        if (value() != null && value() >= count) commit(count - 1);
        rebuild(value() == null ? 0 : value());
        return this;
    }

    @Override
    protected boolean defaultFocusable() {
        return false;
    }

    @Override
    protected void valueShown(Integer page, boolean first) {
        rebuild(page == null ? 0 : page);
    }

    private void rebuild(int current) {
        clearChildren();
        addChild(Button.icon(Icons.CHEVRON_LEFT).variant(ButtonVariant.GHOST).size(ControlSize.SMALL)
            .disabled(current <= 0).label("Previous page").onClick(() -> commit(Math.max(0, current - 1))));
        int previous = -1;
        for (int page = 0; page < pages; page++) {
            boolean shown = page == 0 || page == pages - 1 || Math.abs(page - current) <= 1;
            if (!shown) continue;
            if (previous >= 0 && page - previous > 1) addChild(new Text("…").tertiary());
            int target = page;
            Button button = new Button(String.valueOf(page + 1)).size(ControlSize.SMALL)
                .variant(page == current ? ButtonVariant.TINTED : ButtonVariant.GHOST)
                .onClick(() -> commit(target));
            button.padding(0, 4).minWidth(12);
            addChild(button);
            previous = page;
        }
        addChild(Button.icon(Icons.CHEVRON_RIGHT).variant(ButtonVariant.GHOST).size(ControlSize.SMALL)
            .disabled(current >= pages - 1).label("Next page").onClick(() -> commit(Math.min(pages - 1, current + 1))));
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return row.measure(children(), constraints);
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        row.arrange(children(), x, y, width, height);
    }
}
