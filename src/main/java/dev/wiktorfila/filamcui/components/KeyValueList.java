package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.FlexLayout;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.render.Canvas;
import dev.wiktorfila.filamcui.style.TextRole;
import java.util.function.Supplier;

/**
 * Labelled readings, label on the left and value on the right, like FilaScope's frame-time and memory columns.
 * Values can be live: they are read once per frame, and since digits are tabular, changing numbers do not shift.
 *
 * <pre>{@code
 * Ui.keyValues()
 *     .row("Players", () -> server.online() + " / " + server.max())
 *     .row("Version", server.version());
 * }</pre>
 */
public final class KeyValueList extends Container<KeyValueList> {
    private final FlexLayout column = new FlexLayout(Axis.VERTICAL);

    public KeyValueList() {
        column.setGap(4);
    }

    public KeyValueList row(String key, String value) {
        return add(pair(key, new Text(value)));
    }

    /** A row whose value follows a getter. */
    public KeyValueList row(String key, Supplier<? extends CharSequence> value) {
        return add(pair(key, new Text(value)));
    }

    private static Flex pair(String key, Text value) {
        Text label = new Text(key).role(TextRole.CAPTION).secondary().singleLine().shrink(1);
        value.role(TextRole.CAPTION_STRONG).singleLine().align(Canvas.Align.RIGHT).shrink(0);
        return new Flex(Axis.HORIZONTAL).gap(8).add(label, new Spacer(0).grow(1), value);
    }

    /** Space between rows. */
    public KeyValueList gap(float units) {
        column.setGap(units);
        markLayoutDirty();
        return this;
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return column.measure(children(), constraints);
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        column.arrange(children(), x, y, width, height);
    }
}
