package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.FlexLayout;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.ui.Icons;
import java.util.List;
import java.util.Objects;

/**
 * The path to the current page of a {@link Navigator}: earlier pages are links back, the current page is plain
 * text. It updates itself as the navigator moves.
 *
 * <pre>{@code
 * column(Ui.breadcrumbs(pages), pages)
 * }</pre>
 */
public final class Breadcrumbs extends Container<Breadcrumbs> {
    private final FlexLayout row = new FlexLayout(Axis.HORIZONTAL);
    private final Navigator navigator;

    public Breadcrumbs(Navigator navigator) {
        this.navigator = Objects.requireNonNull(navigator);
        row.setGap(3);
        row.setAlignItems(Align.CENTER);
        navigator.onNavigate(ignored -> rebuild());
        rebuild();
    }

    private void rebuild() {
        clearChildren();
        List<Navigator.Page> pages = navigator.pages();
        for (int i = 0; i < pages.size(); i++) {
            boolean current = i == pages.size() - 1;
            if (i > 0) addChild(new IconView(Icons.CHEVRON_RIGHT).iconSize(5).tertiary());
            if (current) {
                addChild(new Text(pages.get(i).title()).role(TextRole.BODY_STRONG).singleLine());
            } else {
                int index = i;
                Button link = new Button(pages.get(i).title()).variant(ButtonVariant.GHOST)
                    .onClick(() -> navigator.backTo(index));
                link.padding(0, 4);
                addChild(link);
            }
        }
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
