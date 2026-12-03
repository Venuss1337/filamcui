package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.PaintContext;

/**
 * A hairline that separates groups. Horizontal separators stretch across a column; vertical ones stretch down a
 * row. FilaScope structures whole pages with these instead of cards.
 */
public final class Separator extends Element<Separator> {
    private final Axis axis;

    public Separator(Axis axis) {
        this.axis = axis;
        pointerTransparent(true);
        alignSelf(Align.STRETCH);
    }

    @Override
    protected Slot defaultSlot() {
        return Slots.SEPARATOR;
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        float line = lineWidth();
        return axis == Axis.HORIZONTAL ? constraints.clamp(0, line) : constraints.clamp(line, 0);
    }

    private float lineWidth() {
        var theme = effectiveTheme();
        return theme == null ? 0.5f : theme.shape().line();
    }

    @Override
    protected void paint(PaintContext context) {
        var style = mainStyle().update(context, context.states());
        int color = style.fill() != null ? style.fill().start() : context.theme().colors().hairline();
        context.rectangle(context.bounds(), color);
    }
}
