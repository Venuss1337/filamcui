package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.ui.Element;
import java.util.Collection;

/**
 * An element whose children you manage: rows, columns, grids and stacks. Adding or removing children updates the
 * interface on the next frame; added children inherit the theme and attach to the live interface immediately.
 */
public abstract class Container<S extends Container<S>> extends Element<S> {
    /** Appends children in order. */
    public S add(Element<?>... elements) {
        for (Element<?> element : elements) addChild(element);
        return self();
    }

    public S addAll(Collection<? extends Element<?>> elements) {
        for (Element<?> element : elements) addChild(element);
        return self();
    }

    /** Inserts a child at a position among the current children. */
    public S insert(int index, Element<?> element) {
        insertChild(index, element);
        return self();
    }

    public S remove(Element<?> element) {
        removeChild(element);
        return self();
    }

    /** Removes every child. Removed children detach: their subscriptions close and animations stop. */
    public S clear() {
        clearChildren();
        return self();
    }

    /** Replaces all children. */
    public S setChildren(Collection<? extends Element<?>> elements) {
        clearChildren();
        return addAll(elements);
    }
}
