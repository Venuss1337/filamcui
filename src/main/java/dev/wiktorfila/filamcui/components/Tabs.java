package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.Theme;
import java.util.List;
import java.util.function.Function;

/**
 * A tab bar: the pages of a view, with the lens that glides to the current one, as in FilaScope's header.
 * Tabs size to their labels. Pair it with content yourself, or use {@code Ui.tabView} which switches pages with a
 * matching slide.
 */
public final class Tabs<T> extends ChoiceBar<T, Tabs<T>> {
    public Tabs(List<T> options, Function<? super T, String> labels) {
        super(options, labels, Slots.TABS_INDICATOR, Slots.TAB, false);
    }

    @Override
    protected Slot defaultSlot() {
        return Slots.TABS_TRACK;
    }

    @Override
    protected float barHeight(Theme theme) {
        return theme.sizes().controlMedium();
    }

    @Override
    protected String narrationRole() {
        return "tab";
    }
}
