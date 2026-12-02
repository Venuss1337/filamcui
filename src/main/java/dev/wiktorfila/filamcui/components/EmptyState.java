package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.render.Canvas;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icon;

/**
 * What a list, table or page shows when it has nothing to show: an icon, a title, a sentence that says why or what
 * to do, and optionally an action. FilaScope uses these for "Profiling is off" and "No capture".
 *
 * <pre>{@code
 * Ui.emptyState(Icons.SEARCH, "No servers match", "Try a shorter search.").action(button("Clear search"))
 * }</pre>
 */
public final class EmptyState extends Container<EmptyState> {
    private final Flex content = new Flex(Axis.VERTICAL).gap(4).align(Align.CENTER);

    public EmptyState(Icon icon, String title, String message) {
        if (icon != null) content.add(new IconView(icon).iconSize(14).margin(0, 0, 4, 0).tertiary());
        content.add(new Text(title).role(TextRole.HEADING).align(Canvas.Align.CENTER));
        if (message != null && !message.isEmpty()) {
            content.add(new Text(message).role(TextRole.CAPTION).tertiary().align(Canvas.Align.CENTER).maxWidth(220));
        }
        addChild(content);
        padding(16);
    }

    /** Adds a button or other action under the message. */
    public EmptyState action(Element<?> action) {
        content.add(action.margin(6, 0, 0, 0));
        return this;
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        // Centred in whatever space the empty state is given.
        var size = content.measure(Constraints.loose(width, height));
        content.place(x + (width - size.width()) / 2, y + (height - size.height()) / 2, size.width(), size.height());
    }
}
