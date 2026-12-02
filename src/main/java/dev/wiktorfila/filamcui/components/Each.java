package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.FlexLayout;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.state.Observable;
import dev.wiktorfila.filamcui.ui.Element;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * A column (or row) with one element per item of an observable list, kept in step with it.
 *
 * <pre>{@code
 * ListState<Player> players = ListState.of();
 * Ui.each(players, Player::id, player -> row(playerHead(player.name()), text(player.name()))).gap(4)
 * }</pre>
 *
 * <p>When the list changes, elements are matched to items by key: an item that stays keeps its element and that
 * element's state, new items get new elements, and elements of removed items detach. Use it for short dynamic
 * lists of varied content. For long lists use {@link ListView}, which only builds visible rows.
 */
public final class Each<T> extends Container<Each<T>> {
    private final FlexLayout layout;
    private final Function<? super T, ?> keyOf;
    private final Function<? super T, ? extends Element<?>> builder;
    private final Map<Object, Element<?>> byKey = new HashMap<>();
    private final Map<Object, T> itemByKey = new HashMap<>();

    public Each(Observable<? extends List<T>> items, Function<? super T, ?> key, Function<? super T, ? extends Element<?>> builder) {
        this(Axis.VERTICAL, items, key, builder);
    }

    public Each(Axis axis, Observable<? extends List<T>> items, Function<? super T, ?> key,
                Function<? super T, ? extends Element<?>> builder) {
        this.layout = new FlexLayout(axis);
        this.keyOf = Objects.requireNonNull(key);
        this.builder = Objects.requireNonNull(builder);
        watch(items, this::update);
    }

    public Each<T> gap(float units) {
        layout.setGap(units);
        markLayoutDirty();
        return this;
    }

    private void update(List<T> items) {
        List<Element<?>> next = new ArrayList<>(items.size());
        Map<Object, Element<?>> kept = new HashMap<>();
        Map<Object, T> keptItems = new HashMap<>();
        for (T item : items) {
            Object key = keyOf.apply(item);
            if (kept.containsKey(key)) throw new IllegalArgumentException("Duplicate key in Ui.each: " + key);
            Element<?> element = byKey.get(key);
            // An item with the same key but different contents gets a fresh element, so it never shows stale data.
            if (element == null || !Objects.equals(itemByKey.get(key), item)) element = builder.apply(item);
            kept.put(key, element);
            keptItems.put(key, item);
            next.add(element);
        }
        // Detach elements whose items are gone, then put the rest in the new order. Kept elements are moved, not
        // removed and added again, so they stay attached and keep their running animations.
        for (Element<?> old : List.copyOf(children())) {
            if (!kept.containsValue(old)) removeChild(old);
        }
        for (int index = 0; index < next.size(); index++) {
            Element<?> element = next.get(index);
            if (element.parent() == this) moveChild(element, index);
            else insertChild(index, element);
        }
        byKey.clear();
        byKey.putAll(kept);
        itemByKey.clear();
        itemByKey.putAll(keptItems);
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
