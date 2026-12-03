package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.MotionSpec;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.layout.StackLayout;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A stack of pages with animated transitions: the navigation of multi-page interfaces.
 *
 * <pre>{@code
 * Navigator pages = new Navigator(Navigator.Page.of("Servers", ServerList::new));
 * pages.push(Navigator.Page.of(server.name(), () -> new ServerDetails(server)));   // typed data: just pass it
 * pages.back();
 * }</pre>
 *
 * <ul>
 *   <li><b>State.</b> Pages under the current one stay alive: their content keeps its state, such as scroll
 *   position and typed text, while detached. Popped pages are discarded.</li>
 *   <li><b>Back.</b> Escape inside a {@code UiScreen}, the mouse back button, and {@link #back()} return to the
 *   previous page. At the first page they do nothing, so the screen can close.</li>
 *   <li><b>Motion.</b> The new page slides in a short distance while fading, on the glide spring; going back
 *   reverses the direction. A transition can be interrupted by another one without jumps. Under reduced motion
 *   pages swap immediately.</li>
 * </ul>
 */
public final class Navigator extends Element<Navigator> {
    /** One page: a title and its content, built on first use and kept while the page is in the stack. */
    public static final class Page {
        private final String title;
        private final Supplier<? extends Element<?>> builder;
        private Element<?> content;

        private Page(String title, Supplier<? extends Element<?>> builder) {
            this.title = Objects.requireNonNull(title);
            this.builder = Objects.requireNonNull(builder);
        }

        public static Page of(String title, Supplier<? extends Element<?>> builder) {
            return new Page(title, builder);
        }

        public static Page of(String title, Element<?> content) {
            Page page = new Page(title, () -> content);
            page.content = content;
            return page;
        }

        public String title() {
            return title;
        }

        Element<?> content() {
            if (content == null) content = Objects.requireNonNull(builder.get(), "Page builder returned null");
            return content;
        }
    }

    /** How pages change. */
    public enum Transition { SLIDE, FADE, NONE }

    private static final float SLIDE_DISTANCE = 34;
    private final StackLayout layout = new StackLayout();
    private final List<Page> stack = new ArrayList<>();
    private final AnimatedFloat progress = new AnimatedFloat(1, MotionSpec.INSTANT);
    private Transition transition = Transition.SLIDE;
    private Page leaving;
    private int direction = 1;
    private final List<Consumer<Navigator>> listeners = new ArrayList<>();

    public Navigator(Page first) {
        layout.setHorizontal(Align.STRETCH);
        layout.setVertical(Align.STRETCH);
        stack.add(Objects.requireNonNull(first));
        addChild(first.content());
        setWantsFrames(true);
    }

    public Navigator transition(Transition value) {
        transition = Objects.requireNonNull(value);
        return this;
    }

    /** Runs after every navigation, for titles and breadcrumbs. */
    public Navigator onNavigate(Consumer<Navigator> listener) {
        listeners.add(Objects.requireNonNull(listener));
        return this;
    }

    public Page current() {
        return stack.getLast();
    }

    /** The pages from the first to the current. */
    public List<Page> pages() {
        return List.copyOf(stack);
    }

    public boolean canGoBack() {
        return stack.size() > 1;
    }

    public void push(Page page) {
        Page from = current();
        stack.add(Objects.requireNonNull(page));
        show(from, page, 1);
    }

    /** Returns to the previous page. Returns false at the first page. */
    public boolean back() {
        if (!canGoBack()) return false;
        Page from = stack.removeLast();
        show(from, current(), -1);
        return true;
    }

    /** Returns to the page at {@code index}, discarding the pages above it. */
    public void backTo(int index) {
        if (index < 0 || index >= stack.size() - 1) return;
        Page from = current();
        while (stack.size() > index + 1) stack.removeLast();
        show(from, current(), -1);
    }

    /** Replaces the current page. */
    public void replace(Page page) {
        Page from = stack.removeLast();
        stack.add(Objects.requireNonNull(page));
        show(from, page, 1);
    }

    /** Clears the history and shows {@code page}. */
    public void reset(Page page) {
        Page from = current();
        stack.clear();
        stack.add(Objects.requireNonNull(page));
        show(from, page, 1);
    }

    /**
     * Shows {@code to}, animating from {@code from}. Pages already removed from the stack are discarded when the
     * transition finishes: their content detaches and nothing refers to them any more.
     */
    private void show(Page from, Page to, int newDirection) {
        // An unfinished transition is cut short: its leaving page simply goes, which never jumps visually because
        // it is already fading out.
        if (leaving != null && leaving != to) removeChild(leaving.content());
        leaving = from == to ? null : from;
        direction = newDirection;
        Element<?> incoming = to.content();
        if (incoming.parent() != this) addChild(incoming);
        if (root() == null || transition == Transition.NONE || root().reducedMotion()) {
            progress.snapTo(1);
        } else {
            progress.setSpec(effectiveTheme().motion().glide());
            progress.snapTo(0);
            progress.animateTo(1, root());
        }
        applyTransition();
        for (Consumer<Navigator> listener : List.copyOf(listeners)) listener.accept(this);
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        applyTransition();
    }

    private void applyTransition() {
        float t = root() != null ? Math.clamp(progress.value(root()), 0, 1.2f) : 1;
        Element<?> incoming = current().content();
        float shift = transition == Transition.SLIDE ? SLIDE_DISTANCE : 0;
        incoming.translate((1 - t) * shift * direction, 0).opacity(Math.clamp(t * 1.35f - 0.35f, 0, 1));
        if (leaving != null) {
            leaving.content().translate(-t * shift * direction, 0).opacity(Math.clamp(1 - t * 1.35f, 0, 1));
            if (!progress.isAnimating() && t >= 0.999f) finishTransition();
        }
        if (leaving == null) incoming.translate(0, 0).opacity(1);
    }

    private void finishTransition() {
        if (leaving == null) return;
        Element<?> content = leaving.content();
        if (content.parent() == this) removeChild(content);
        content.translate(0, 0).opacity(1);
        leaving = null;
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return layout.measure(children(), constraints);
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        layout.arrange(children(), x, y, width, height);
    }

    @Override
    protected boolean clipsChildren() {
        return true;
    }

    @Override
    protected boolean onPointerDown(PointerEvent event) {
        if (event.button() == PointerEvent.BACK) return back();
        return false;
    }
}
