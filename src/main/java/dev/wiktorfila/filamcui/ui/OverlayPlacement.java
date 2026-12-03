package dev.wiktorfila.filamcui.ui;

import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Anchor;
import java.util.Objects;

/**
 * Where an overlay appears. Every placement keeps the overlay inside the screen with a small margin: anchored
 * overlays flip to the opposite side when the preferred side has no room, then shift along the edge.
 */
public sealed interface OverlayPlacement {
    /** Which side of the anchor an anchored overlay prefers. */
    enum Side { ABOVE, BELOW, LEFT, RIGHT }

    /** Centred on the screen. Dialogs use it. */
    record Centered() implements OverlayPlacement {}

    /**
     * Next to an element, on {@code side}, aligned to its start, centre or end along that side, {@code gap} units
     * away. With {@code matchWidth}, the overlay is at least as wide as the anchor, as dropdown lists are.
     */
    record Anchored(Element<?> anchor, Side side, Align align, float gap, boolean matchWidth) implements OverlayPlacement {
        public Anchored {
            Objects.requireNonNull(anchor);
            Objects.requireNonNull(side);
            Objects.requireNonNull(align);
        }
    }

    /** With its top left at a screen point, as context menus are. */
    record AtPoint(float x, float y) implements OverlayPlacement {}

    /** At a point of the screen, such as the bottom right corner, {@code margin} units in from the edges. */
    record AtScreenAnchor(Anchor anchor, float margin) implements OverlayPlacement {
        public AtScreenAnchor {
            Objects.requireNonNull(anchor);
        }
    }

    static OverlayPlacement centered() {
        return new Centered();
    }

    static OverlayPlacement below(Element<?> anchor) {
        return new Anchored(anchor, Side.BELOW, Align.START, 3, false);
    }

    static OverlayPlacement above(Element<?> anchor) {
        return new Anchored(anchor, Side.ABOVE, Align.CENTER, 4, false);
    }

    /** Below the anchor and at least as wide as it, as a dropdown list. */
    static OverlayPlacement dropdown(Element<?> anchor) {
        return new Anchored(anchor, Side.BELOW, Align.START, 3, true);
    }

    static OverlayPlacement at(float x, float y) {
        return new AtPoint(x, y);
    }

    static OverlayPlacement screen(Anchor anchor, float margin) {
        return new AtScreenAnchor(anchor, margin);
    }
}
