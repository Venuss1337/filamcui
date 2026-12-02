package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.layout.StackLayout;

/**
 * Layers children in the same space, later ones on top. The stack is as large as its largest child, and each
 * child is aligned within it. Use it for a badge over an avatar, a label over an image, or a background element
 * behind content. Children can also be positioned absolutely within it.
 */
public final class Stack extends Container<Stack> {
    private final StackLayout layout = new StackLayout();

    /** Default alignment of children: horizontal, then vertical. Children override it with justifySelf and alignSelf. */
    public Stack align(Align horizontal, Align vertical) {
        layout.setHorizontal(horizontal);
        layout.setVertical(vertical);
        markLayoutDirty();
        return this;
    }

    /** Centres every child. */
    public Stack center() {
        return align(Align.CENTER, Align.CENTER);
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return layout.measure(children(), constraints);
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        layout.arrange(children(), x, y, width, height);
    }
}
