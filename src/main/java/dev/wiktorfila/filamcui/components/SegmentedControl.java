package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.Theme;
import java.util.List;
import java.util.function.Function;

/**
 * A row of equal segments, one of which is selected, for choosing between a few modes or presets. FilaScope uses
 * one for its frame-history length and glass quality.
 *
 * <pre>{@code
 * Ui.segmented(List.of(Quality.values()), Quality::label).bind(quality)
 * }</pre>
 *
 * <p>Left and Right change the selection while focused. Use {@link Tabs} to switch between pages instead.
 */
public final class SegmentedControl<T> extends ChoiceBar<T, SegmentedControl<T>> {
    public SegmentedControl(List<T> options, Function<? super T, String> labels) {
        super(options, labels, Slots.SEGMENTED_INDICATOR, Slots.SEGMENT, true);
    }

    @Override
    protected Slot defaultSlot() {
        return Slots.SEGMENTED_TRACK;
    }

    @Override
    protected float barHeight(Theme theme) {
        return theme.sizes().controlSmall() + 2;
    }

    @Override
    protected String narrationRole() {
        return "segmented control";
    }
}
