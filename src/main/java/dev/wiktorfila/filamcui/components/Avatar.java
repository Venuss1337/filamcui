package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.render.Canvas;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.text.TextStyle;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.PaintContext;
import java.util.Locale;
import java.util.Objects;

/**
 * A round mark for a person or entity: their initials on a tinted circle. For players, prefer
 * {@code Ui.playerHead(...)}, which shows their skin; use an avatar when there is no skin, such as for a team.
 */
public final class Avatar extends Element<Avatar> {
    private final String initials;
    private float side = 16;

    public Avatar(String name) {
        initials = initialsOf(Objects.requireNonNull(name));
        shrink(0);
        label(name);
    }

    @Override
    protected Slot defaultSlot() {
        return Slots.AVATAR;
    }

    /** Diameter in GUI units. 16 by default. */
    public Avatar diameter(float units) {
        side = units;
        markLayoutDirty();
        return this;
    }

    /** Up to two letters: the first letters of the first two words, or the first two letters of one word. */
    static String initialsOf(String name) {
        String[] words = name.trim().split("\\s+");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) continue;
            result.appendCodePoint(word.codePointAt(0));
            if (result.length() >= 2) break;
        }
        if (result.codePointCount(0, result.length()) == 1 && words[0].codePointCount(0, words[0].length()) > 1) {
            result.appendCodePoint(words[0].codePointAt(words[0].offsetByCodePoints(0, 1)));
        }
        return result.toString().toUpperCase(Locale.ROOT);
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return constraints.clamp(side, side);
    }

    @Override
    protected void paint(PaintContext context) {
        super.paint(context);
        TextStyle base = context.theme().font(TextRole.CAPTION_STRONG);
        TextStyle font = base.withSize(Math.max(4, context.height() * 0.38f));
        context.text(font, initials, context.centerX(), PaintContext.centeredBaseline(context.y(), context.height(), font),
            context.contentColor(), Canvas.Align.CENTER);
    }
}
