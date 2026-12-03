package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.MotionSpec;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.state.Observable;
import dev.wiktorfila.filamcui.ui.Element;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Shows one page per value, sliding between pages in the direction of their order, as FilaScope's pages do. Drive
 * it with any selector: tabs, a sidebar, a segmented control or your own state.
 *
 * <pre>{@code
 * State<Section> section = State.of(Section.GENERAL);
 * row(sidebar.bind(section), new PageSwitcher<>(List.of(Section.values()), section, this::page).grow(1))
 * }</pre>
 *
 * <ul>
 *   <li>Each page is built the first time it is shown and kept, so its state, such as scroll position, survives
 *   switching away and back.</li>
 *   <li>The incoming page slides in from the side of its position in {@code order}; the outgoing one slides away
 *   and fades. All pages share one spring over their indices, so switching again mid-transition redirects the
 *   motion smoothly instead of restarting it.</li>
 *   <li>Pages that have finished leaving are detached until shown again. Under reduced motion pages swap.</li>
 * </ul>
 */
public final class PageSwitcher<T> extends Element<PageSwitcher<T>> {
    private static final float SHIFT = 34;
    private final List<T> order;
    private final Function<? super T, ? extends Element<?>> builder;
    private final Map<T, Element<?>> pages = new HashMap<>();
    private final Map<Element<?>, T> owners = new HashMap<>();
    private final AnimatedFloat position = new AnimatedFloat(0, MotionSpec.INSTANT);
    private T current;

    public PageSwitcher(List<T> order, Observable<T> selected, Function<? super T, ? extends Element<?>> builder) {
        if (order.isEmpty()) throw new IllegalArgumentException("Add at least one page");
        this.order = List.copyOf(order);
        this.builder = Objects.requireNonNull(builder);
        setWantsFrames(true);
        watch(selected, this::show);
    }

    /** The page for a value, building it if needed. */
    public Element<?> page(T value) {
        return pages.computeIfAbsent(value, key -> {
            Element<?> page = Objects.requireNonNull(builder.apply(key), "Page builder returned null");
            owners.put(page, key);
            return page;
        });
    }

    private void show(T value) {
        if (value == null || Objects.equals(value, current)) return;
        boolean first = current == null;
        current = value;
        Element<?> page = page(value);
        if (page.parent() != this) addChild(page);
        int index = Math.max(0, order.indexOf(value));
        if (first || root() == null) {
            position.snapTo(index);
        } else {
            position.setSpec(effectiveTheme().motion().glide());
            position.animateTo(index, root());
        }
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        float at = root() != null ? position.value(root()) : order.indexOf(current);
        // Each attached page is offset by its distance from the spring's position and fades with it.
        for (int i = children().size() - 1; i >= 0; i--) {
            Element<?> page = children().get(i);
            T value = owners.get(page);
            float distance = order.indexOf(value) - at;
            boolean isCurrent = Objects.equals(value, current);
            if (!isCurrent && Math.abs(distance) >= 0.98f && !position.isAnimating()) {
                removeChild(page);
                page.translate(0, 0).opacity(1);
                continue;
            }
            float clamped = Math.clamp(distance, -1, 1);
            page.translate(clamped * SHIFT, 0).opacity(Math.clamp(1 - Math.abs(clamped) * 1.35f, 0, 1));
        }
    }

    @Override
    protected boolean clipsChildren() {
        return true;
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        if (current == null) return Size.ZERO;
        Size size = page(current).measure(constraints);
        return constraints.clamp(size.width(), size.height());
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        for (Element<?> page : children()) {
            page.measure(Constraints.tight(width, height));
            page.place(x, y, width, height);
        }
    }
}
