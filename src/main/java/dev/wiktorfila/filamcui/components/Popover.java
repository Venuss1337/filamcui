package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Overlay;
import dev.wiktorfila.filamcui.ui.OverlayPlacement;
import java.util.Objects;

/**
 * Shows any content in a floating panel next to an element, closing when the player clicks elsewhere or presses
 * Escape. Use it for small forms, previews and pickers; use {@link Menu} for lists of commands.
 *
 * <pre>{@code
 * button("Color").onClick(() -> Popover.show(colorButton, colorPicker));
 * }</pre>
 */
public final class Popover {
    private Popover() {}

    /** Opens below the anchor. */
    public static Overlay show(Element<?> anchor, Element<?> content) {
        return show(anchor, content, OverlayPlacement.Side.BELOW);
    }

    public static Overlay show(Element<?> anchor, Element<?> content, OverlayPlacement.Side side) {
        Objects.requireNonNull(anchor.root(), "The anchor must be part of a live interface");
        Flex panel = new Flex(Axis.VERTICAL).add(content);
        panel.styleSlot(Slots.POPOVER).padding(8);
        return anchor.root().show(panel, new OverlayPlacement.Anchored(anchor, side, Align.START, 4, false))
            .dismissOnOutsideClick();
    }
}
