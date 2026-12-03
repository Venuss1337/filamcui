package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.ui.Element;

/**
 * Empty space. {@code Ui.spacer()} grows to fill leftover space in a row or column, pushing its neighbours apart;
 * {@code Ui.spacer(8)} is a fixed gap.
 */
public final class Spacer extends Element<Spacer> {
    private final float size;

    public Spacer(float size) {
        this.size = size;
        pointerTransparent(true);
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return constraints.clamp(size, size);
    }
}
