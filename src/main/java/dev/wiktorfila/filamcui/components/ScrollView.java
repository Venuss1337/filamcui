package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.MotionSpec;
import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.style.InteractionState;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.KeyPress;
import dev.wiktorfila.filamcui.ui.PaintContext;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import dev.wiktorfila.filamcui.ui.ScrollEvent;
import dev.wiktorfila.filamcui.ui.StylePart;
import java.util.Objects;

/**
 * Shows part of a larger content element and scrolls through it.
 *
 * <ul>
 *   <li><b>Sizing.</b> The view is as large as its content until the parent limits it. Give it a height, or
 *   {@code grow(1)} in a column, so it has something to scroll within.</li>
 *   <li><b>Input.</b> The mouse wheel scrolls with momentum. Dragging the scroll bar moves directly; clicking its
 *   track pages. Page Up, Page Down, Home and End work while something inside has focus. Keyboard focus moving to
 *   an element inside scrolls it into view.</li>
 *   <li><b>Nesting.</b> A view that cannot scroll further in the wheel's direction lets the wheel pass to an outer
 *   view.</li>
 *   <li><b>Position.</b> {@link #scrollTo}, {@link #scrollToStart()} and {@link #scrollToEnd()} scroll in code.
 *   {@link #position(ScrollPosition)} keeps the position in an object you own, so it survives rebuilding the
 *   view or reopening the screen.</li>
 * </ul>
 *
 * <p>Hairlines appear at an edge when content is hidden beyond it, as in FilaScope.
 */
public final class ScrollView extends Element<ScrollView> {
    private static final float BAR_WIDTH = 2.5f;
    private static final float BAR_HIT_WIDTH = 7;
    private static final float BAR_INSET = 2;

    /** A scroll position kept outside the view. */
    public static final class ScrollPosition {
        private float offset;

        public float offset() {
            return offset;
        }
    }

    private final Element<?> content;
    private final Scroller scroller = new Scroller();
    private final StylePart bar = new StylePart(Slots.SCROLLBAR);
    private final AnimatedFloat barPresence = new AnimatedFloat(0, MotionSpec.INSTANT);
    private Axis axis = Axis.VERTICAL;
    private ScrollPosition keptPosition;
    private float offset;
    private float contentLength;
    private float viewportLength;
    private boolean draggingBar;
    private float dragGrabOffset;
    private double lastActivity = -10;

    public ScrollView(Element<?> content) {
        this.content = Objects.requireNonNull(content);
        addChild(content);
        setWantsFrames(true);
    }

    /** Scrolls sideways instead of vertically. */
    public ScrollView horizontal() {
        axis = Axis.HORIZONTAL;
        markLayoutDirty();
        return this;
    }

    /** Keeps the scroll position in {@code position}, restoring it when the view is created again. */
    public ScrollView position(ScrollPosition position) {
        keptPosition = position;
        offset = position.offset;
        if (root() != null) scroller.place(offset, root().now());
        else scroller.place(offset, 0);
        return this;
    }

    public Element<?> content() {
        return content;
    }

    /** The current offset from the start, in GUI units. */
    public float offset() {
        return offset;
    }

    /** The largest offset: how far the content extends past the viewport. */
    public float maxOffset() {
        return Math.max(0, contentLength - viewportLength);
    }

    public void scrollTo(float target, boolean animate) {
        if (root() == null) {
            scroller.place(target, 0);
            offset = Math.clamp(target, 0, maxOffset());
            return;
        }
        if (animate) scroller.glideTo(target, root().now(), root().reducedMotion());
        else scroller.place(Math.clamp(target, 0, maxOffset()), root().now());
        activity();
    }

    public void scrollToStart() {
        scrollTo(0, true);
    }

    public void scrollToEnd() {
        scrollTo(maxOffset(), true);
    }

    @Override
    protected boolean clipsChildren() {
        return true;
    }

    @Override
    protected float scrollOffsetX() {
        return axis == Axis.HORIZONTAL ? offset : 0;
    }

    @Override
    protected float scrollOffsetY() {
        return axis == Axis.VERTICAL ? offset : 0;
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        Constraints open = axis == Axis.VERTICAL
            ? new Constraints(constraints.minWidth(), constraints.maxWidth(), 0, Constraints.INFINITE)
            : new Constraints(0, Constraints.INFINITE, constraints.minHeight(), constraints.maxHeight());
        Size size = content.measure(open);
        return constraints.clamp(size.width(), size.height());
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        Constraints open = axis == Axis.VERTICAL
            ? new Constraints(width, width, 0, Constraints.INFINITE)
            : new Constraints(0, Constraints.INFINITE, height, height);
        Size size = content.measure(open);
        if (axis == Axis.VERTICAL) {
            float contentHeight = Math.max(height, size.height());
            content.place(x, y, width, contentHeight);
            contentLength = contentHeight;
            viewportLength = height;
        } else {
            float contentWidth = Math.max(width, size.width());
            content.place(x, y, contentWidth, height);
            contentLength = contentWidth;
            viewportLength = width;
        }
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        if (root() == null || draggingBar) return;
        offset = (float) scroller.advance(root().now(), maxOffset(), root().reducedMotion());
        if (scroller.isMoving()) activity();
        if (keptPosition != null) keptPosition.offset = offset;
    }

    private void activity() {
        if (root() != null) lastActivity = root().now();
    }

    @Override
    protected boolean onScroll(ScrollEvent event) {
        double notches = axis == Axis.VERTICAL ? event.deltaY() : (event.deltaX() != 0 ? event.deltaX() : event.deltaY());
        if (notches == 0 || maxOffset() <= 0 || root() == null) return false;
        // Let the wheel pass to an outer view when this one is already at the end it is scrolling towards.
        float destination = (float) scroller.destination();
        if (notches > 0 && destination <= 0.5f || notches < 0 && destination >= maxOffset() - 0.5f) return false;
        scroller.wheel(notches, root().now(), root().reducedMotion());
        activity();
        return true;
    }

    @Override
    protected boolean onKey(KeyPress key) {
        if (maxOffset() > 0) {
            float page = viewportLength * 0.85f;
            float base = (float) scroller.destination();
            switch (key.key()) {
                case KeyPress.KEY_PAGE_DOWN -> { scrollTo(base + page, true); return true; }
                case KeyPress.KEY_PAGE_UP -> { scrollTo(base - page, true); return true; }
                default -> {}
            }
            Element<?> focusedElement = root() != null ? root().focused() : null;
            boolean editing = focusedElement != null && root().isEditingText();
            if (!editing && key.key() == KeyPress.KEY_HOME) { scrollToStart(); return true; }
            if (!editing && key.key() == KeyPress.KEY_END) { scrollToEnd(); return true; }
        }
        return super.onKey(key);
    }

    @Override
    protected void revealDescendant(Element<?> descendant) {
        if (root() == null || maxOffset() <= 0) return;
        // The descendant's position relative to the content, from where both were last painted.
        var bounds = root().screenBounds(descendant);
        var contentBounds = root().screenBounds(content);
        float start = axis == Axis.VERTICAL ? bounds.y() - contentBounds.y() : bounds.x() - contentBounds.x();
        float length = axis == Axis.VERTICAL ? bounds.height() : bounds.width();
        float margin = 8;
        if (start - margin < offset) scrollTo(start - margin, true);
        else if (start + length + margin > offset + viewportLength) scrollTo(start + length + margin - viewportLength, true);
    }

    // Scroll bar

    private float thumbLength() {
        float track = viewportLength - 2 * BAR_INSET;
        return Math.max(12, track * viewportLength / Math.max(contentLength, 1));
    }

    private float thumbStart() {
        float track = viewportLength - 2 * BAR_INSET - thumbLength();
        return BAR_INSET + (maxOffset() <= 0 ? 0 : track * Math.clamp(offset / maxOffset(), 0, 1));
    }

    private boolean onBar(PointerEvent event) {
        return maxOffset() > 0 && (axis == Axis.VERTICAL
            ? event.x() >= width() - BAR_HIT_WIDTH
            : event.y() >= height() - BAR_HIT_WIDTH);
    }

    @Override
    protected boolean onPointerDown(PointerEvent event) {
        if (!event.isPrimary() || !onBar(event)) return false;
        float along = axis == Axis.VERTICAL ? event.y() : event.x();
        float start = thumbStart();
        float length = thumbLength();
        if (along >= start && along <= start + length) {
            draggingBar = true;
            dragGrabOffset = along - start;
        } else {
            // A click on the track pages towards the click.
            float page = viewportLength * 0.85f;
            scrollTo(offset + (along < start ? -page : page), true);
        }
        activity();
        return true;
    }

    @Override
    protected void onPointerDrag(PointerEvent event) {
        if (!draggingBar || root() == null) return;
        float along = axis == Axis.VERTICAL ? event.y() : event.x();
        float track = viewportLength - 2 * BAR_INSET - thumbLength();
        float fraction = track <= 0 ? 0 : Math.clamp((along - dragGrabOffset - BAR_INSET) / track, 0, 1);
        offset = fraction * maxOffset();
        scroller.place(offset, root().now());
        if (keptPosition != null) keptPosition.offset = offset;
        activity();
    }

    @Override
    protected void onPointerUp(PointerEvent event, boolean inside) {
        draggingBar = false;
    }

    @Override
    protected void paintOverChildren(PaintContext context) {
        if (maxOffset() <= 0.5f) return;
        Theme theme = context.theme();
        float line = theme.shape().line();
        int hairline = theme.colors().border();
        // Edge hairlines tell the player there is more content beyond that edge.
        if (axis == Axis.VERTICAL) {
            if (offset > 0.5f) context.rectangle(context.x(), context.y(), context.width(), line, hairline);
            if (offset < maxOffset() - 0.5f) context.rectangle(context.x(), context.bottom() - line, context.width(), line, hairline);
        }

        boolean overBar = isHovered() && root() != null && root().hovered() == this;
        boolean recent = context.now() - lastActivity < 1.2;
        barPresence.setSpec(theme.motion().quick());
        barPresence.animateTo(draggingBar || isHovered() || recent ? 1 : 0.35f, context);
        float presence = barPresence.value(context);
        int states = (overBar ? InteractionState.HOVERED.bit() : 0) | (draggingBar ? InteractionState.PRESSED.bit() : 0);
        bar.update(theme, states, context);
        float start = thumbStart();
        float length = thumbLength();
        Rect thumb = axis == Axis.VERTICAL
            ? new Rect(context.right() - BAR_WIDTH - 1.5f, context.y() + start, BAR_WIDTH, length)
            : new Rect(context.x() + start, context.bottom() - BAR_WIDTH - 1.5f, length, BAR_WIDTH);
        try (var fade = context.fade(presence)) {
            bar.paintBox(context, thumb);
        }
    }
}
