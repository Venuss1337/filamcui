package dev.wiktorfila.filamcui.demo.showcase;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.Flex;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.ui.Element;

/**
 * The showcase's page vocabulary, in FilaScope's manner: a page title with a sentence, then groups that are named
 * by a small label and separated by space and hairlines rather than boxed in cards.
 */
final class Blocks {
    private Blocks() {}

    /** A scrolling page: a title, a one-line description, then the groups. */
    static Element<?> page(String title, String description, Element<?>... groups) {
        Flex column = column(heading(title), caption(description).margin(0, 0, 6, 0)).gap(4);
        for (int i = 0; i < groups.length; i++) {
            if (i > 0) column.add(separator().margin(8, 0, 8, 0));
            column.add(groups[i]);
        }
        return scroll(column.padding(2, 10, 14, 2)).grow(1);
    }

    /** One group: a spaced-capitals label, an optional note, and the demonstrated content. */
    static Flex group(String label, String note, Element<?> content) {
        Flex column = column(label(label.toUpperCase(java.util.Locale.ROOT))).gap(5);
        if (note != null && !note.isEmpty()) column.add(caption(note));
        column.add(content.margin(3, 0, 0, 0));
        return column;
    }

    /** A setting: name and description on the left, the control on the right. */
    static Flex setting(String name, String description, Element<?> control) {
        Flex text = column(text(name).role(TextRole.BODY_STRONG), caption(description)).gap(2);
        return row(text.shrink(1), spacer(), control).gap(10).align(Align.CENTER);
    }
}
