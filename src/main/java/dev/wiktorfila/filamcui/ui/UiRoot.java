package dev.wiktorfila.filamcui.ui;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.MotionClock;
import dev.wiktorfila.filamcui.animation.MotionContext;
import dev.wiktorfila.filamcui.animation.MotionPreferences;
import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.layout.Visibility;
import dev.wiktorfila.filamcui.render.Canvas;
import dev.wiktorfila.filamcui.style.InteractionState;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.style.Themes;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * The host of one interface: a screen, a HUD or anything else that draws elements. It owns the element tree, the
 * clock, focus, hover, pointer capture and overlays, and turns frames and input events into element calls.
 *
 * <p>{@code UiScreen} and {@code UiHud} create and drive a root for you. Drive one yourself only to embed
 * FilaMCUI elements into an existing screen: call {@link #frame} once per frame during GUI extraction, forward
 * input to the {@code pointer...}, {@link #scroll}, {@link #keyPress} and {@link #character} methods, and call
 * {@link #dispose()} when the host goes away.
 *
 * <h2>A frame</h2>
 * <ol>
 *   <li><b>Clock.</b> The motion clock advances; long pauses are skipped.</li>
 *   <li><b>Updates.</b> Elements that asked for frame updates check their watched values and advance playbacks.
 *   State changes made here, or by input since the last frame, may invalidate layout.</li>
 *   <li><b>Layout.</b> If anything changed, or the screen size did, the tree is measured and placed. Overlays are
 *   placed next to their anchors.</li>
 *   <li><b>Hover.</b> The pointer is tested against what was painted last frame, which is what the player saw.</li>
 *   <li><b>Paint.</b> The tree is painted depth first, then the overlays above it. Each painted element records its
 *   screen rectangle and clip, in paint order. That record is the hit-test structure for the next input event.</li>
 * </ol>
 *
 * <h2>Input</h2>
 * Hit testing walks the paint record backwards, so the topmost visible element wins, overlays included, and
 * clipping and visual transforms are respected exactly. A modal overlay blocks everything painted before it.
 * Events go to the hit element first and bubble to its ancestors until one consumes them. The element that
 * consumes a button press captures the pointer until release. Disabled elements consume pointer input without
 * reacting, so clicks never fall through them.
 *
 * <p>Keys go to the focused element and bubble up. Unconsumed Tab moves focus; unconsumed Escape closes the
 * topmost overlay; anything else unconsumed returns false so the host can handle it, for example by closing the
 * screen. The focus ring is shown only after keyboard input.
 */
public final class UiRoot implements MotionContext {
    private static final double TOOLTIP_DELAY = 0.32;
    private static final double TOOLTIP_WARM = 0.35;
    private static final float OVERLAY_MARGIN = 4;

    private final Element<?> content;
    private final UiPlatform platform;
    private final MotionClock clock = new MotionClock();
    private final PaintContext paintContext = new PaintContext(this);
    private Theme theme;
    private Boolean reducedMotionOverride;
    private double now;
    private float viewportWidth;
    private float viewportHeight;
    private boolean layoutDirty = true;
    private boolean disposed;
    private int frameIndex;

    // Elements that asked for per-frame updates. Iterated over a copy so updates may add or remove elements.
    private final List<Element<?>> frameElements = new ArrayList<>();
    private Element<?>[] frameSnapshot = new Element<?>[0];

    // The paint record: elements in the order painted this frame, and the start of the topmost modal overlay.
    private final List<Element<?>> painted = new ArrayList<>();
    private int modalBarrier;

    // Pointer and focus.
    private float pointerX = -1e6f;
    private float pointerY = -1e6f;
    private Element<?> hovered;
    private final List<Element<?>> hoverChain = new ArrayList<>();
    private Element<?> captured;
    private int capturedButton;
    private Element<?> focused;
    private boolean focusVisible;
    private CursorKind cursor = CursorKind.DEFAULT;

    // Overlays, bottom to top, and the tooltip.
    private final List<Overlay> overlays = new ArrayList<>();
    private final StylePart scrimStyle = new StylePart(Slots.SCRIM);
    private Overlay tooltipOverlay;
    private Element<?> tooltipTarget;
    private Element<?> tooltipShownFor;
    private double tooltipSince;
    private double tooltipLastVisible = -10;

    private FocusListener focusListener;
    private final Map<Class<?>, Object> services = new HashMap<>();

    /** Notified when focus moves, for narration. */
    @FunctionalInterface
    public interface FocusListener {
        void focusChanged(Element<?> focused, boolean byKeyboard);
    }

    public UiRoot(Element<?> content, Theme theme, UiPlatform platform) {
        this.content = Objects.requireNonNull(content);
        this.theme = Objects.requireNonNull(theme);
        this.platform = Objects.requireNonNull(platform);
        if (content.parent() != null) throw new IllegalArgumentException("The root element cannot have a parent");
        content.attach(this);
    }

    /** A root with the default theme and no platform services, for tests. */
    public static UiRoot headless(Element<?> content) {
        return new UiRoot(content, Themes.defaultTheme(), UiPlatform.headless());
    }

    public Element<?> content() { return content; }
    public Theme theme() { return theme; }
    public UiPlatform platform() { return platform; }
    public float viewportWidth() { return viewportWidth; }
    public float viewportHeight() { return viewportHeight; }

    public void setTheme(Theme next) {
        theme = Objects.requireNonNull(next);
        markAllDirty(content);
        for (Overlay overlay : overlays) markAllDirty(overlay.content);
    }

    private static void markAllDirty(Element<?> element) {
        element.markLayoutDirty();
        for (Element<?> child : element.children()) markAllDirty(child);
    }

    /** Forces reduced motion on or off for this interface, or follows the global preference when null. */
    public void setReducedMotion(Boolean value) {
        reducedMotionOverride = value;
    }

    @Override
    public boolean reducedMotion() {
        return reducedMotionOverride != null ? reducedMotionOverride : MotionPreferences.reducedMotion();
    }

    @Override
    public double now() {
        return now;
    }

    public void setFocusListener(FocusListener listener) {
        focusListener = listener;
    }

    /**
     * A per-interface helper object, created on first request. Components keep state that belongs to the whole
     * interface here, such as the stack of toasts, instead of in global state, so separate screens never share it.
     */
    public <T> T service(Class<T> type, Function<UiRoot, T> factory) {
        Object existing = services.get(type);
        if (existing == null) {
            existing = Objects.requireNonNull(factory.apply(this));
            services.put(type, existing);
        }
        return type.cast(existing);
    }

    /** The cursor the hovered element asks for. The host applies it. */
    public CursorKind cursor() {
        return cursor;
    }

    void layoutChanged() {
        layoutDirty = true;
    }

    // ============================================================================================================
    // Frame

    /** Runs one frame with the system clock. {@code canvas} may be null for a headless frame. */
    public void frame(Canvas canvas, float width, float height) {
        frame(canvas, width, height, System.nanoTime(), true);
    }

    /**
     * Runs one frame. {@code active} false, for an unfocused window, freezes the motion clock. The canvas may be
     * null, in which case layout, hover and hit records are produced without drawing.
     */
    public void frame(Canvas canvas, float width, float height, long nanoTime, boolean active) {
        if (disposed) throw new IllegalStateException("This interface has been disposed");
        frameIndex++;
        now = clock.tick(nanoTime, active);
        if (width != viewportWidth || height != viewportHeight) {
            viewportWidth = width;
            viewportHeight = height;
            layoutDirty = true;
        }

        runFrameUpdates();
        updateOverlayPresence();
        updateTooltip();
        if (layoutDirty) {
            layoutDirty = false;
            Size size = content.measure(Constraints.tight(width, height));
            content.place(0, 0, size.width(), size.height());
        }
        layoutOverlays();
        updateHover();
        paint(canvas);
    }

    private void runFrameUpdates() {
        if (frameElements.isEmpty()) return;
        frameSnapshot = frameElements.toArray(frameSnapshot);
        int count = frameElements.size();
        for (int i = 0; i < count; i++) {
            Element<?> element = frameSnapshot[i];
            frameSnapshot[i] = null;
            if (element.root() == this) element.onFrame();
        }
    }

    void registerFrameElement(Element<?> element) {
        if (!frameElements.contains(element)) frameElements.add(element);
    }

    void unregisterFrameElement(Element<?> element) {
        frameElements.remove(element);
    }

    // ============================================================================================================
    // Painting and the paint record

    // The mapping from canvas coordinates to screen coordinates at the current point of the traversal:
    // screen = scale * canvas + offset. Transforms of animated elements change it.
    private float mapScaleX = 1;
    private float mapScaleY = 1;
    private float mapOffsetX;
    private float mapOffsetY;
    // The current clip in screen coordinates.
    private float clipLeft;
    private float clipTop;
    private float clipRight;
    private float clipBottom;

    private void paint(Canvas canvas) {
        painted.clear();
        modalBarrier = 0;
        paintContext.begin(canvas);
        mapScaleX = mapScaleY = 1;
        mapOffsetX = mapOffsetY = 0;
        clipLeft = 0;
        clipTop = 0;
        clipRight = viewportWidth;
        clipBottom = viewportHeight;

        paintTree(content, 0, 0, theme, theme.colors().text());
        for (Overlay overlay : overlays) {
            if (canvas != null) canvas.layer();
            paintOverlay(overlay);
        }
        paintContext.begin(null);
    }

    private void paintOverlay(Overlay overlay) {
        float presence = Math.clamp(overlay.presence.value(this), 0, 1);
        if (overlay.modal) modalBarrier = painted.size();
        Theme overlayTheme = overlay.content.effectiveTheme();
        if (overlay.scrim && presence > 0.001f) {
            scrimStyle.update(overlayTheme, 0, this);
            try (var fade = paintContext.fade(presence)) {
                paintContext.set(overlayTheme, 0, 0, viewportWidth, viewportHeight, 0, 0);
                scrimStyle.paintBox(paintContext, new Rect(0, 0, viewportWidth, viewportHeight));
            }
        }
        if (presence <= 0.001f) return;
        // Entering content rises a few units towards its final place, or grows slightly when centred.
        float travel = (1 - presence) * overlayTheme.motion().travel() * 0.6f;
        float offsetX = 0;
        float offsetY = 0;
        float growth = 1;
        switch (overlay.placement) {
            case OverlayPlacement.Anchored anchored -> {
                switch (anchored.side()) {
                    case BELOW -> offsetY = -travel;
                    case ABOVE -> offsetY = travel;
                    case LEFT -> offsetX = travel;
                    case RIGHT -> offsetX = -travel;
                }
            }
            case OverlayPlacement.Centered centered -> growth = 0.96f + 0.04f * presence;
            case OverlayPlacement.AtScreenAnchor corner -> offsetY = corner.anchor().y() > 0.5f ? travel : -travel;
            case OverlayPlacement.AtPoint point -> offsetY = -travel * 0.5f;
        }
        Element<?> overlayContent = overlay.content;
        float centerX = overlayContent.x() + overlayContent.width() / 2;
        float centerY = overlayContent.y() + overlayContent.height() / 2;
        float translateX = offsetX + centerX * (1 - growth);
        float translateY = offsetY + centerY * (1 - growth);
        try (var scope = paintContext.transform(translateX, translateY, growth, growth, presence)) {
            float savedScaleX = mapScaleX, savedScaleY = mapScaleY, savedOffsetX = mapOffsetX, savedOffsetY = mapOffsetY;
            mapOffsetX = mapScaleX * translateX + mapOffsetX;
            mapOffsetY = mapScaleY * translateY + mapOffsetY;
            mapScaleX *= growth;
            mapScaleY *= growth;
            paintTree(overlayContent, 0, 0, overlayTheme, overlayTheme.colors().text());
            mapScaleX = savedScaleX;
            mapScaleY = savedScaleY;
            mapOffsetX = savedOffsetX;
            mapOffsetY = savedOffsetY;
        }
    }

    /**
     * Paints one element and its subtree. {@code parentX} and {@code parentY} are the canvas position of the
     * parent's border box, already including the parent's scroll offset.
     */
    private void paintTree(Element<?> element, float parentX, float parentY, Theme inheritedTheme, int inheritedColor) {
        if (element.layoutProperties().visibility() != Visibility.VISIBLE) return;
        Theme elementTheme = element.ownTheme() != null ? element.ownTheme() : inheritedTheme;
        element.updateStyle(elementTheme, this);
        StylePart style = element.mainStyle();
        boolean styled = !style.isUnstyled();
        float opacity = element.opacity() * (styled ? style.opacity(this) : 1);
        float scale = element.scale() * (styled ? style.scale(this) : 1);
        if (opacity <= 0.002f) return;

        float left = parentX + element.x() + element.translationX();
        float top = parentY + element.y() + element.translationY();
        float right = left + element.width();
        float bottom = top + element.height();
        if (mapScaleX == 1 && mapScaleY == 1) {
            // Snap edges, not sizes, so neighbours that touch keep touching after rounding.
            left = snap(left, mapOffsetX);
            top = snap(top, mapOffsetY);
            right = snap(right, mapOffsetX);
            bottom = snap(bottom, mapOffsetY);
        }

        float savedScaleX = mapScaleX, savedScaleY = mapScaleY, savedOffsetX = mapOffsetX, savedOffsetY = mapOffsetY;
        float savedClipLeft = clipLeft, savedClipTop = clipTop, savedClipRight = clipRight, savedClipBottom = clipBottom;
        PaintContext.Scope transform = null;
        if (scale != 1 || opacity < 1) {
            // Scale about the element's centre: p' = c + s(p - c) = c(1 - s) + s p.
            float centerX = (left + right) / 2;
            float centerY = (top + bottom) / 2;
            float translateX = centerX * (1 - scale);
            float translateY = centerY * (1 - scale);
            transform = paintContext.transform(translateX, translateY, scale, scale, opacity);
            mapOffsetX = mapScaleX * translateX + mapOffsetX;
            mapOffsetY = mapScaleY * translateY + mapOffsetY;
            mapScaleX *= scale;
            mapScaleY *= scale;
        }

        recordPainted(element, left, top, right, bottom);
        int states = element.states();
        paintContext.set(elementTheme, left, top, right - left, bottom - top, states, inheritedColor);
        element.paint(paintContext);
        int childColor = styled ? style.foreground(this, inheritedColor) : inheritedColor;

        List<Element<?>> children = element.children();
        if (!children.isEmpty()) {
            PaintContext.Scope clip = null;
            if (element.clipsContent()) {
                clip = paintContext.clip(new Rect(left, top, Math.max(0, right - left), Math.max(0, bottom - top)));
                clipLeft = Math.max(clipLeft, mapScaleX * left + mapOffsetX);
                clipTop = Math.max(clipTop, mapScaleY * top + mapOffsetY);
                clipRight = Math.min(clipRight, mapScaleX * right + mapOffsetX);
                clipBottom = Math.min(clipBottom, mapScaleY * bottom + mapOffsetY);
            }
            float childOriginX = left - element.scrollOffsetX();
            float childOriginY = top - element.scrollOffsetY();
            for (Element<?> child : paintOrder(children)) {
                paintTree(child, childOriginX, childOriginY, elementTheme, childColor);
            }
            if (clip != null) clip.close();
            clipLeft = savedClipLeft;
            clipTop = savedClipTop;
            clipRight = savedClipRight;
            clipBottom = savedClipBottom;
        }

        paintContext.set(elementTheme, left, top, right - left, bottom - top, states, inheritedColor);
        element.paintOverChildren(paintContext);
        if (transform != null) transform.close();
        mapScaleX = savedScaleX;
        mapScaleY = savedScaleY;
        mapOffsetX = savedOffsetX;
        mapOffsetY = savedOffsetY;
    }

    private static final Comparator<Element<?>> BY_Z_INDEX = Comparator.comparingInt(e -> e.layoutProperties().zIndex());

    /** Children sorted by z-index, stable, without allocating when no child has one. */
    private static List<Element<?>> paintOrder(List<Element<?>> children) {
        for (Element<?> child : children) {
            if (child.layoutProperties().zIndex() != 0) {
                List<Element<?>> sorted = new ArrayList<>(children);
                sorted.sort(BY_Z_INDEX);
                return sorted;
            }
        }
        return children;
    }

    private float snap(float value, float offset) {
        int scale = Math.max(1, platform.guiScale());
        return Math.round((value + offset) * scale) / (float) scale - offset;
    }

    private void recordPainted(Element<?> element, float left, float top, float right, float bottom) {
        element.paintedLeft = mapScaleX * left + mapOffsetX;
        element.paintedTop = mapScaleY * top + mapOffsetY;
        element.paintedRight = mapScaleX * right + mapOffsetX;
        element.paintedBottom = mapScaleY * bottom + mapOffsetY;
        element.paintedScaleX = mapScaleX;
        element.paintedScaleY = mapScaleY;
        element.clipLeft = clipLeft;
        element.clipTop = clipTop;
        element.clipRight = clipRight;
        element.clipBottom = clipBottom;
        element.paintedFrame = frameIndex;
        painted.add(element);
    }

    /** True if the element was painted in the latest frame. */
    public boolean wasPainted(Element<?> element) {
        return element.paintedFrame == frameIndex && element.root() == this;
    }

    /** The element's rectangle on screen as painted in the latest frame, in GUI units. */
    public Rect screenBounds(Element<?> element) {
        return new Rect(element.paintedLeft, element.paintedTop,
            Math.max(0, element.paintedRight - element.paintedLeft), Math.max(0, element.paintedBottom - element.paintedTop));
    }

    // ============================================================================================================
    // Hit testing and hover

    /** The topmost element under a screen point that receives input, or null. */
    public Element<?> hitTest(float x, float y) {
        for (int i = painted.size() - 1; i >= modalBarrier; i--) {
            Element<?> element = painted.get(i);
            if (element.root() != this || element.isPointerTransparent()) continue;
            if (contains(element, x, y)) return element;
        }
        return null;
    }

    private static boolean contains(Element<?> element, float x, float y) {
        return x >= element.paintedLeft && x < element.paintedRight && y >= element.paintedTop && y < element.paintedBottom
            && x >= element.clipLeft && x < element.clipRight && y >= element.clipTop && y < element.clipBottom;
    }

    private void updateHover() {
        Element<?> target = captured != null ? captured : hitTest(pointerX, pointerY);
        if (target != hovered) {
            hovered = target;
            // Hover applies to the hit element and all its ancestors, so a card highlights when its text is hovered.
            List<Element<?>> nextChain = new ArrayList<>();
            for (Element<?> node = target; node != null; node = node.parent()) nextChain.add(node);
            for (Element<?> previous : hoverChain) {
                if (!nextChain.contains(previous)) previous.setRootState(InteractionState.HOVERED, false);
            }
            for (Element<?> next : nextChain) next.setRootState(InteractionState.HOVERED, true);
            hoverChain.clear();
            hoverChain.addAll(nextChain);
        }
        cursor = CursorKind.DEFAULT;
        for (Element<?> node = hovered; node != null; node = node.parent()) {
            CursorKind kind = node.cursorKind();
            if (kind != null) {
                cursor = kind;
                break;
            }
        }
    }

    public Element<?> hovered() {
        return hovered;
    }

    /** The pointer position in screen GUI units, as of the latest input or frame. */
    public float pointerX() {
        return pointerX;
    }

    public float pointerY() {
        return pointerY;
    }

    // ============================================================================================================
    // Pointer input. Coordinates are screen GUI units.

    public void pointerMove(float x, float y) {
        pointerX = x;
        pointerY = y;
        if (captured != null) {
            captured.onPointerDrag(relative(captured, new PointerEvent(x, y, x, y, capturedButton, 0, 0)));
        }
    }

    /** Hides hover, as when the pointer leaves the window. */
    public void pointerLeave() {
        pointerMove(-1e6f, -1e6f);
    }

    public boolean pointerDown(float x, float y, int button, int modifiers, int clickCount) {
        pointerX = x;
        pointerY = y;
        focusVisible = false;
        refreshFocusRing();
        Element<?> target = hitTest(x, y);

        // Light dismiss: a click outside the topmost dismissible overlay closes it and goes no further.
        Overlay top = topOverlay();
        if (top != null && top.dismissOnOutsideClick && (target == null || !isInside(target, top.content))) {
            top.close();
            return true;
        }
        if (target == null) {
            clearFocus();
            return false;
        }

        Element<?> focusTarget = null;
        for (Element<?> node = target; node != null; node = node.parent()) {
            if (node.isFocusable() && !node.isDisabled()) {
                focusTarget = node;
                break;
            }
        }
        if (focusTarget != null) focus(focusTarget, false);
        else clearFocus();

        PointerEvent event = new PointerEvent(x, y, x, y, button, modifiers, clickCount);
        for (Element<?> node = target; node != null; node = node.parent()) {
            if (node.isDisabled()) return true;
            if (node.onPointerDown(relative(node, event))) {
                captured = node;
                capturedButton = button;
                if (button == PointerEvent.PRIMARY) node.setRootState(InteractionState.PRESSED, true);
                return true;
            }
        }
        return false;
    }

    public boolean pointerUp(float x, float y, int button, int modifiers) {
        pointerX = x;
        pointerY = y;
        if (captured == null || button != capturedButton) return false;
        Element<?> releasing = captured;
        captured = null;
        releasing.setRootState(InteractionState.PRESSED, false);
        boolean inside = contains(releasing, x, y);
        releasing.onPointerUp(relative(releasing, new PointerEvent(x, y, x, y, button, modifiers, 1)), inside);
        return true;
    }

    public boolean scroll(float x, float y, double deltaX, double deltaY, int modifiers) {
        pointerX = x;
        pointerY = y;
        Element<?> target = hitTest(x, y);
        ScrollEvent event = new ScrollEvent(x, y, x, y, deltaX, deltaY, modifiers);
        for (Element<?> node = target; node != null; node = node.parent()) {
            if (node.isDisabled()) return true;
            ScrollEvent local = event.relativeTo((x - node.paintedLeft) / node.paintedScaleX, (y - node.paintedTop) / node.paintedScaleY);
            if (node.onScroll(local)) return true;
        }
        return false;
    }

    private static PointerEvent relative(Element<?> element, PointerEvent event) {
        float localX = (event.screenX() - element.paintedLeft) / element.paintedScaleX;
        float localY = (event.screenY() - element.paintedTop) / element.paintedScaleY;
        return event.relativeTo(localX, localY);
    }

    public Element<?> captured() {
        return captured;
    }

    // ============================================================================================================
    // Keyboard input and focus

    public boolean keyPress(KeyPress key) {
        if (!focusVisible) {
            focusVisible = true;
            refreshFocusRing();
        }
        for (Element<?> node = focused; node != null; node = node.parent()) {
            if (node.isDisabled()) break;
            if (node.onKey(key)) return true;
        }
        if (key.isTab()) {
            moveFocus(!key.hasShift());
            return true;
        }
        if (key.isEscape()) {
            Overlay top = topOverlay();
            if (top != null && top.dismissOnEscape) {
                top.close();
                return true;
            }
        }
        return false;
    }

    public boolean character(int codepoint) {
        if (focused == null || focused.isDisabled()) return false;
        return focused.onCharacter(codepoint);
    }

    public Element<?> focused() {
        return focused;
    }

    /** True when the focused element accepts text, so the host should keep keys away from game controls. */
    public boolean isEditingText() {
        return focused != null && focused.acceptsTextInput();
    }

    /** Moves focus to an element. {@code byKeyboard} shows the focus ring. */
    public void focus(Element<?> element, boolean byKeyboard) {
        if (element != null && (element.root() != this || element.isDisabled())) return;
        if (byKeyboard) focusVisible = true;
        if (element == focused) {
            refreshFocusRing();
            return;
        }
        Element<?> previous = focused;
        focused = element;
        if (previous != null) {
            previous.setRootState(InteractionState.FOCUSED, false);
            if (previous.acceptsTextInput()) platform.textInput(previous, false);
            previous.onFocusChanged(false);
        }
        if (element != null) {
            if (element.acceptsTextInput()) platform.textInput(element, true);
            element.onFocusChanged(true);
            if (byKeyboard) {
                for (Element<?> node = element.parent(); node != null; node = node.parent()) node.revealDescendant(element);
            }
        }
        refreshFocusRing();
        if (focusListener != null) focusListener.focusChanged(element, byKeyboard);
    }

    public void clearFocus() {
        focus(null, false);
    }

    private void refreshFocusRing() {
        if (focused != null) focused.setRootState(InteractionState.FOCUSED, focusVisible);
    }

    /** Moves focus to the next or previous focusable element within the active scope, wrapping around. */
    public void moveFocus(boolean forward) {
        Element<?> scope = focusScope();
        List<Element<?>> order = new ArrayList<>();
        collectFocusable(scope, order);
        if (order.isEmpty()) return;
        int index = order.indexOf(focused);
        int next;
        if (index < 0) next = forward ? 0 : order.size() - 1;
        else next = Math.floorMod(index + (forward ? 1 : -1), order.size());
        focus(order.get(next), true);
    }

    /** The topmost modal overlay's content, or the main content. */
    private Element<?> focusScope() {
        for (int i = overlays.size() - 1; i >= 0; i--) {
            Overlay overlay = overlays.get(i);
            if (overlay.modal && overlay.isOpen()) return overlay.content;
        }
        return content;
    }

    private static void collectFocusable(Element<?> element, List<Element<?>> out) {
        if (element.layoutProperties().visibility() != Visibility.VISIBLE || element.isDisabled()) return;
        if (element.isFocusable()) out.add(element);
        for (Element<?> child : element.children()) collectFocusable(child, out);
    }

    private static boolean isInside(Element<?> element, Element<?> ancestor) {
        return element == ancestor || element.isDescendantOf(ancestor);
    }

    // ============================================================================================================
    // Overlays

    /** Opens an overlay. Its content joins this interface until the overlay closes. */
    public Overlay show(Element<?> overlayContent, OverlayPlacement placement) {
        Objects.requireNonNull(overlayContent);
        AnimatedFloat presence = new AnimatedFloat(0, theme.motion().enter());
        Overlay overlay = new Overlay(overlayContent, placement, presence);
        overlay.root = this;
        if (overlayContent.ownTheme() == null && placement instanceof OverlayPlacement.Anchored anchored) {
            // An overlay opened from a themed subtree keeps that subtree's theme.
            Theme anchorTheme = anchored.anchor().effectiveTheme();
            if (anchorTheme != null && anchorTheme != theme) overlayContent.theme(anchorTheme);
        }
        overlay.returnFocusTo = focused;
        overlays.add(overlay);
        overlayContent.attach(this);
        presence.animateTo(1, this);
        return overlay;
    }

    /** Called by {@link Overlay#close()}: starts the exit animation and returns focus. */
    void overlayClosing(Overlay overlay) {
        overlay.presence.setSpec(theme.motion().fade());
        overlay.presence.animateTo(0, this);
        if (focused != null && isInside(focused, overlay.content)) {
            Element<?> restore = overlay.returnFocusTo;
            focus(restore != null && restore.root() == this ? restore : null, focusVisible);
        }
        if (captured != null && isInside(captured, overlay.content)) captured = null;
    }

    private void updateOverlayPresence() {
        for (int i = overlays.size() - 1; i >= 0; i--) {
            Overlay overlay = overlays.get(i);
            if (overlay.isClosing() && overlay.presence.value(this) <= 0.001f && !overlay.presence.isAnimating()) {
                overlays.remove(i);
                overlay.content.detach();
                overlay.finishClose();
            }
        }
    }

    /** The topmost overlay that has not started closing, ignoring passive ones such as tooltips and toasts. */
    public Overlay topOverlay() {
        for (int i = overlays.size() - 1; i >= 0; i--) {
            Overlay overlay = overlays.get(i);
            if (overlay.isOpen() && !overlay.passive) return overlay;
        }
        return null;
    }

    /** Every overlay, bottom to top, including closing ones. */
    public List<Overlay> overlays() {
        return List.copyOf(overlays);
    }

    private void layoutOverlays() {
        for (Overlay overlay : overlays) {
            Element<?> overlayContent = overlay.content;
            float maxWidth = Math.max(0, viewportWidth - 2 * OVERLAY_MARGIN);
            float maxHeight = Math.max(0, viewportHeight - 2 * OVERLAY_MARGIN);
            float minWidth = 0;
            if (overlay.placement instanceof OverlayPlacement.Anchored anchored && anchored.matchWidth()) {
                minWidth = Math.min(maxWidth, Math.max(0, anchored.anchor().paintedRight - anchored.anchor().paintedLeft));
            }
            Size size = overlayContent.measure(new Constraints(minWidth, maxWidth, 0, maxHeight));
            float[] position = position(overlay, size);
            overlayContent.place(position[0], position[1], size.width(), size.height());
        }
    }

    private float[] position(Overlay overlay, Size size) {
        float width = size.width();
        float height = size.height();
        float x;
        float y;
        switch (overlay.placement) {
            case OverlayPlacement.Centered centered -> {
                x = (viewportWidth - width) / 2;
                y = (viewportHeight - height) / 2;
            }
            case OverlayPlacement.AtPoint point -> {
                x = point.x();
                y = point.y();
                if (x + width > viewportWidth - OVERLAY_MARGIN) x = point.x() - width;
                if (y + height > viewportHeight - OVERLAY_MARGIN) y = point.y() - height;
            }
            case OverlayPlacement.AtScreenAnchor corner -> {
                float margin = corner.margin();
                x = margin + (viewportWidth - 2 * margin - width) * corner.anchor().x();
                y = margin + (viewportHeight - 2 * margin - height) * corner.anchor().y();
            }
            case OverlayPlacement.Anchored anchored -> {
                float[] anchoredPosition = anchoredPosition(anchored, width, height);
                x = anchoredPosition[0];
                y = anchoredPosition[1];
            }
        }
        x = Math.clamp(x, OVERLAY_MARGIN, Math.max(OVERLAY_MARGIN, viewportWidth - OVERLAY_MARGIN - width));
        y = Math.clamp(y, OVERLAY_MARGIN, Math.max(OVERLAY_MARGIN, viewportHeight - OVERLAY_MARGIN - height));
        return new float[]{x, y};
    }

    /** Positions next to the anchor, flipping to the opposite side when the preferred side lacks room. */
    private float[] anchoredPosition(OverlayPlacement.Anchored placement, float width, float height) {
        Element<?> anchor = placement.anchor();
        float left = anchor.paintedLeft;
        float top = anchor.paintedTop;
        float right = anchor.paintedRight;
        float bottom = anchor.paintedBottom;
        float gap = placement.gap();
        OverlayPlacement.Side side = placement.side();
        switch (side) {
            case BELOW -> { if (bottom + gap + height > viewportHeight - OVERLAY_MARGIN && top - gap - height >= OVERLAY_MARGIN) side = OverlayPlacement.Side.ABOVE; }
            case ABOVE -> { if (top - gap - height < OVERLAY_MARGIN && bottom + gap + height <= viewportHeight - OVERLAY_MARGIN) side = OverlayPlacement.Side.BELOW; }
            case RIGHT -> { if (right + gap + width > viewportWidth - OVERLAY_MARGIN && left - gap - width >= OVERLAY_MARGIN) side = OverlayPlacement.Side.LEFT; }
            case LEFT -> { if (left - gap - width < OVERLAY_MARGIN && right + gap + width <= viewportWidth - OVERLAY_MARGIN) side = OverlayPlacement.Side.RIGHT; }
        }
        Align align = placement.align();
        float x;
        float y;
        if (side == OverlayPlacement.Side.BELOW || side == OverlayPlacement.Side.ABOVE) {
            y = side == OverlayPlacement.Side.BELOW ? bottom + gap : top - gap - height;
            x = switch (align) {
                case CENTER -> (left + right - width) / 2;
                case END -> right - width;
                default -> left;
            };
        } else {
            x = side == OverlayPlacement.Side.RIGHT ? right + gap : left - gap - width;
            y = switch (align) {
                case CENTER -> (top + bottom - height) / 2;
                case END -> bottom - height;
                default -> top;
            };
        }
        return new float[]{x, y};
    }

    // ============================================================================================================
    // Tooltips: a short delay before the first one; moving between targets while one shows swaps immediately.

    private void updateTooltip() {
        Element<?> target = null;
        // No tooltips while dragging: the pointer is busy.
        if (captured == null) {
            for (Element<?> node = hovered; node != null; node = node.parent()) {
                if (node.tooltipContent() != null) {
                    target = node;
                    break;
                }
            }
        }
        if (target != tooltipTarget) {
            boolean warm = now - tooltipLastVisible < TOOLTIP_WARM;
            tooltipTarget = target;
            tooltipSince = warm ? now - TOOLTIP_DELAY : now;
        }
        boolean show = target != null && now - tooltipSince >= TOOLTIP_DELAY && wasPainted(target);
        if (show && tooltipShownFor != target) {
            if (tooltipOverlay != null) tooltipOverlay.close();
            Element.Tooltip text = target.tooltipContent();
            // A new bubble each time: the previous one may still be fading out in its own overlay.
            TooltipBubble bubble = new TooltipBubble();
            bubble.setText(text.title().get(), text.detail() == null ? null : text.detail().get());
            tooltipOverlay = show(bubble, new OverlayPlacement.Anchored(target, OverlayPlacement.Side.ABOVE, Align.CENTER, 4, false))
                .pointerTransparent()
                .passive();
            tooltipShownFor = target;
        } else if (!show && tooltipOverlay != null && tooltipOverlay.isOpen()) {
            tooltipOverlay.close();
            tooltipShownFor = null;
        }
        if (tooltipOverlay != null && tooltipOverlay.isOpen()) tooltipLastVisible = now;
    }

    // ============================================================================================================
    // Bookkeeping called by elements

    void elementDetached(Element<?> element) {
        if (focused == element) {
            if (element.acceptsTextInput()) platform.textInput(element, false);
            focused = null;
            if (focusListener != null) focusListener.focusChanged(null, false);
        }
        if (captured == element) captured = null;
        if (hovered == element) hovered = null;
        hoverChain.remove(element);
        if (tooltipTarget == element) tooltipTarget = null;
        if (tooltipShownFor == element) {
            tooltipShownFor = null;
            if (tooltipOverlay != null) tooltipOverlay.close();
        }
        // Overlays anchored to a detached element have nothing to point at any more.
        for (Overlay overlay : overlays) {
            if (overlay.placement instanceof OverlayPlacement.Anchored anchored && anchored.anchor() == element) overlay.close();
        }
        frameElements.remove(element);
    }

    void elementHidden(Element<?> element) {
        if (focused != null && isInside(focused, element)) clearFocus();
        if (captured != null && isInside(captured, element)) captured = null;
    }

    void elementDisabled(Element<?> element) {
        elementHidden(element);
    }

    void playClickSound(Element<?> element) {
        Theme current = element.effectiveTheme();
        if (current != null && current.interactionSounds()) platform.playClickSound();
    }

    /** The narration of the focused element, or an empty string. */
    public String focusedNarration() {
        return focused != null ? focused.narration() : "";
    }

    /** Detaches everything. Call when the host closes. The root cannot be used afterwards. */
    public void dispose() {
        if (disposed) return;
        clearFocus();
        for (Overlay overlay : List.copyOf(overlays)) {
            overlay.content.detach();
            overlay.finishClose();
        }
        overlays.clear();
        content.detach();
        frameElements.clear();
        painted.clear();
        Arrays.fill(frameSnapshot, null);
        disposed = true;
    }

    public boolean isDisposed() {
        return disposed;
    }
}
