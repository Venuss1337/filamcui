package dev.wiktorfila.filamcui.ui;

import dev.wiktorfila.filamcui.animation.Animation;
import dev.wiktorfila.filamcui.animation.Playback;
import dev.wiktorfila.filamcui.geometry.Insets;
import dev.wiktorfila.filamcui.layout.AbsoluteLayout;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Anchor;
import dev.wiktorfila.filamcui.layout.BoxSizing;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.LayoutNode;
import dev.wiktorfila.filamcui.layout.LayoutProperties;
import dev.wiktorfila.filamcui.layout.Length;
import dev.wiktorfila.filamcui.layout.Position;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.layout.StackLayout;
import dev.wiktorfila.filamcui.layout.Visibility;
import dev.wiktorfila.filamcui.state.Observable;
import dev.wiktorfila.filamcui.state.Subscription;
import dev.wiktorfila.filamcui.style.InteractionState;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Style;
import dev.wiktorfila.filamcui.style.StyleSet;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.text.TextStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;

/**
 * One node of an interface: something with a box that can be laid out, painted and interacted with.
 *
 * <p>Interfaces are trees of elements built once and kept while the screen is open. Elements change in place
 * when state changes; nothing is rebuilt every frame. Layout runs only when something that affects it changed.
 * Painting runs every frame, because Minecraft rebuilds the GUI's draw list every frame.
 *
 * <h2>Configuring an element</h2>
 * Every element has the same fluent methods for layout ({@code width}, {@code padding}, {@code grow}...),
 * appearance ({@code style}, {@code opacity}, {@code theme}), interaction ({@code onClick}, {@code disabled},
 * {@code tooltip}) and state ({@code watch}, {@code visible(observable)}). They return the element itself with its
 * own type, so component methods stay available in a chain:
 *
 * <pre>{@code
 * button("Save").variant(ButtonVariant.PRIMARY).width(80).onClick(settings::save)
 * }</pre>
 *
 * <h2>Lifecycle</h2>
 * An element is <em>attached</em> while it is in the tree of a live {@link UiRoot}. Attaching subscribes its
 * watches and starts its updates. Detaching, when it is removed or its screen closes, closes its subscriptions,
 * stops its playbacks and releases focus, hover and pointer capture. Code in {@link #onAttach} and
 * {@link #onDetach} can rely on that pairing.
 *
 * <h2>Writing a custom element</h2>
 * Extend {@code Element<YourType>} and override what you need: {@link #measureContent} and {@link #arrangeContent}
 * for layout, {@link #paint} for drawing, and the {@code on...} input methods for interaction. See the custom
 * components guide for a complete example.
 *
 * <h2>Threading</h2>
 * Elements belong to the Minecraft client thread. Change them from other threads only through
 * {@code Minecraft.getInstance().execute(...)}.
 *
 * @param <S> the element's own type, returned by the fluent methods
 */
public abstract class Element<S extends Element<S>> implements LayoutNode {
    // ------------------------------------------------------------------------------------------------------------
    // Tree

    private Element<?> parent;
    private final List<Element<?>> children = new ArrayList<>(0);
    private final List<Element<?>> childrenView = Collections.unmodifiableList(children);
    private UiRoot root;

    // ------------------------------------------------------------------------------------------------------------
    // Layout. Bounds are relative to the parent's border box.

    private final LayoutProperties layout = new LayoutProperties();
    private boolean paddingSetExplicitly;
    private float boundsX;
    private float boundsY;
    private float boundsWidth;
    private float boundsHeight;
    private boolean placed;
    private boolean layoutDirty = true;
    // A two-entry measurement cache. Rows and columns measure each child at most a few times per pass, and the
    // final measurement usually repeats an earlier one, so two entries remove most repeated work.
    private Constraints cachedConstraintsA;
    private Size cachedSizeA;
    private Constraints cachedConstraintsB;
    private Size cachedSizeB;
    private boolean cacheSlotA = true;

    // ------------------------------------------------------------------------------------------------------------
    // Appearance

    private final StylePart mainStyle;
    private Theme theme;
    private float opacity = 1;
    private float scale = 1;
    private float translateX;
    private float translateY;
    private boolean clipContent;

    // ------------------------------------------------------------------------------------------------------------
    // Interaction

    private int ownStates;
    private int rootStates;
    private boolean disabled;
    private Boolean focusable;
    private boolean pointerTransparent;
    private CursorKind cursor;
    private Runnable clickHandler;
    private Consumer<PointerEvent> secondaryClickHandler;
    private KeyHandler keyHandler;
    private Tooltip tooltip;
    private String accessibleLabel;

    // Where the element was last painted, in screen GUI units, and the clip it was painted under. Hit testing uses
    // these, so input always matches what the player saw.
    float paintedLeft;
    float paintedTop;
    float paintedRight;
    float paintedBottom;
    float paintedScaleX = 1;
    float paintedScaleY = 1;
    float clipLeft;
    float clipTop;
    float clipRight;
    float clipBottom;
    int paintedFrame = -1;

    // ------------------------------------------------------------------------------------------------------------
    // Lifecycle

    private List<Watch<?>> watches;
    private List<SubscriptionRequest<?>> subscriptionRequests;
    private List<Subscription> subscriptions;
    private List<Playback> playbacks;
    private boolean wantsFrames;

    /** A key handler for {@link #onKeyPress(KeyHandler)}. Return true to consume the key. */
    @FunctionalInterface
    public interface KeyHandler {
        boolean handle(KeyPress key);
    }

    /** A tooltip: a title and an optional detail line, possibly computed when shown. */
    public record Tooltip(Supplier<String> title, Supplier<String> detail) {}

    protected Element() {
        mainStyle = new StylePart(defaultSlot());
    }

    /** The theme slot that styles this element's box, or null for unstyled elements. Override in components. */
    protected Slot defaultSlot() {
        return null;
    }

    @SuppressWarnings("unchecked")
    protected final S self() {
        return (S) this;
    }

    // ============================================================================================================
    // Tree

    public Element<?> parent() {
        return parent;
    }

    /** The children, in paint order. Read-only; containers add and remove through their own methods. */
    public List<Element<?>> children() {
        return childrenView;
    }

    /** The root this element is attached to, or null when it is not part of a live interface. */
    public UiRoot root() {
        return root;
    }

    public boolean isAttached() {
        return root != null;
    }

    protected void addChild(Element<?> child) {
        insertChild(children.size(), child);
    }

    protected void insertChild(int index, Element<?> child) {
        Objects.requireNonNull(child);
        if (child.parent != null) throw new IllegalStateException("Element already has a parent. Remove it first.");
        if (child == this || isDescendantOf(child)) throw new IllegalArgumentException("An element cannot contain itself");
        children.add(index, child);
        child.parent = this;
        if (root != null) child.attach(root);
        markLayoutDirty();
    }

    protected void removeChild(Element<?> child) {
        if (child.parent != this) return;
        if (root != null) child.detach();
        children.remove(child);
        child.parent = null;
        markLayoutDirty();
    }

    /**
     * Moves an existing child to another position among the children. Unlike removing and adding it again, the
     * child stays attached, so its subscriptions and animations continue.
     */
    protected void moveChild(Element<?> child, int index) {
        if (child.parent != this) throw new IllegalArgumentException("Not a child of this element");
        children.remove(child);
        children.add(Math.clamp(index, 0, children.size()), child);
        markLayoutDirty();
    }

    protected void clearChildren() {
        for (int i = children.size() - 1; i >= 0; i--) removeChild(children.get(i));
    }

    /** True when {@code ancestor} is this element's parent, grandparent and so on. */
    public boolean isDescendantOf(Element<?> ancestor) {
        for (Element<?> node = parent; node != null; node = node.parent) {
            if (node == ancestor) return true;
        }
        return false;
    }

    // ============================================================================================================
    // Layout settings

    public S width(float units) { layout.setWidth(Length.fixed(units)); return layoutChanged(); }
    public S width(Length length) { layout.setWidth(length); return layoutChanged(); }
    public S widthPercent(float percent) { layout.setWidth(Length.percent(percent)); return layoutChanged(); }
    public S height(float units) { layout.setHeight(Length.fixed(units)); return layoutChanged(); }
    public S height(Length length) { layout.setHeight(length); return layoutChanged(); }
    public S heightPercent(float percent) { layout.setHeight(Length.percent(percent)); return layoutChanged(); }

    public S size(float width, float height) {
        layout.setWidth(Length.fixed(width));
        layout.setHeight(Length.fixed(height));
        return layoutChanged();
    }

    /** Takes the full width the parent offers. In a row, prefer {@code grow(1)}. */
    public S fillWidth() { return widthPercent(100); }
    public S fillHeight() { return heightPercent(100); }

    public S minWidth(float units) { layout.setMinWidth(Length.fixed(units)); return layoutChanged(); }
    public S maxWidth(float units) { layout.setMaxWidth(Length.fixed(units)); return layoutChanged(); }
    public S minHeight(float units) { layout.setMinHeight(Length.fixed(units)); return layoutChanged(); }
    public S maxHeight(float units) { layout.setMaxHeight(Length.fixed(units)); return layoutChanged(); }

    /** Width divided by height. The free dimension follows the other. */
    public S aspectRatio(float ratio) { layout.setAspectRatio(ratio); return layoutChanged(); }

    /** Space inside the element's edge. Overrides the padding of the element's style. */
    public S padding(float all) { return padding(Insets.all(all)); }
    public S padding(float vertical, float horizontal) { return padding(Insets.symmetric(vertical, horizontal)); }
    public S padding(float top, float right, float bottom, float left) { return padding(Insets.of(top, right, bottom, left)); }

    public S padding(Insets insets) {
        layout.setPadding(insets);
        paddingSetExplicitly = true;
        return layoutChanged();
    }

    /** Space outside the element's edge, kept free of siblings. */
    public S margin(float all) { return margin(Insets.all(all)); }
    public S margin(float vertical, float horizontal) { return margin(Insets.symmetric(vertical, horizontal)); }
    public S margin(float top, float right, float bottom, float left) { return margin(Insets.of(top, right, bottom, left)); }
    public S margin(Insets insets) { layout.setMargin(insets); return layoutChanged(); }

    /** In a row or column: share of the leftover space this element takes. */
    public S grow(float factor) { layout.setGrow(factor); return layoutChanged(); }

    /** In a row or column: how readily this element gives up space when there is too little. 0 never shrinks. */
    public S shrink(float factor) { layout.setShrink(factor); return layoutChanged(); }

    /** In a row or column: the starting size along the flow, before growing or shrinking. */
    public S basis(float units) { layout.setBasis(Length.fixed(units)); return layoutChanged(); }

    /** Cross-axis alignment in a row or column, or vertical alignment in a grid cell or stack. */
    public S alignSelf(Align align) { layout.setAlignSelf(align); return layoutChanged(); }

    /** Horizontal alignment in a grid cell or stack. */
    public S justifySelf(Align align) { layout.setJustifySelf(align); return layoutChanged(); }

    /** In a grid: the zero-based column and row. Unset positions are placed automatically. */
    public S cell(int column, int row) {
        layout.setGridColumn(column, layout.columnSpan());
        layout.setGridRow(row, layout.rowSpan());
        return layoutChanged();
    }

    /** In a grid: how many columns and rows this element covers. */
    public S span(int columns, int rows) {
        layout.setGridColumn(layout.gridColumn(), columns);
        layout.setGridRow(layout.gridRow(), rows);
        return layoutChanged();
    }

    /**
     * Takes the element out of its parent's flow and positions it against the parent's box with {@link #left},
     * {@link #top}, {@link #right}, {@link #bottom} or {@link #anchor}.
     */
    public S absolute() { layout.setPosition(Position.ABSOLUTE); return layoutChanged(); }
    public S left(float units) { layout.setOffsets(units, layout.top(), layout.right(), layout.bottom()); return absolute(); }
    public S top(float units) { layout.setOffsets(layout.left(), units, layout.right(), layout.bottom()); return absolute(); }
    public S right(float units) { layout.setOffsets(layout.left(), layout.top(), units, layout.bottom()); return absolute(); }
    public S bottom(float units) { layout.setOffsets(layout.left(), layout.top(), layout.right(), units); return absolute(); }

    /** Absolute, stretched over the whole parent minus {@code units} on each side. */
    public S inset(float units) { layout.setOffsets(units, units, units, units); return absolute(); }

    /** Absolute, with this element's anchor point on the same point of the parent. */
    public S anchor(Anchor anchor) { layout.setAnchor(anchor); return absolute(); }

    /** Paint and hit-test order among siblings. Higher is on top. Ties keep tree order. */
    public S zIndex(int value) {
        layout.setZIndex(value);
        return self();
    }

    /** False removes the element from layout, painting and input. */
    public S visible(boolean value) {
        Visibility next = value ? Visibility.VISIBLE : Visibility.GONE;
        if (layout.visibility() == next) return self();
        layout.setVisibility(next);
        if (!value && root != null) root.elementHidden(this);
        return layoutChanged();
    }

    /** Follows an observable: shown while it is true. */
    public S visible(Observable<Boolean> value) {
        return watch(value, this::visible);
    }

    /** Keeps the element's space but neither paints it nor lets it receive input. */
    public S invisible(boolean value) {
        Visibility next = value ? Visibility.HIDDEN : Visibility.VISIBLE;
        if (layout.visibility() == next) return self();
        layout.setVisibility(next);
        return self();
    }

    public boolean isVisible() {
        return layout.visibility() == Visibility.VISIBLE;
    }

    /** Every layout setting, for layout algorithms and advanced use. Prefer the fluent methods. */
    @Override
    public LayoutProperties layoutProperties() {
        return layout;
    }

    private S layoutChanged() {
        markLayoutDirty();
        return self();
    }

    // ============================================================================================================
    // Layout results and protocol

    /** Position relative to the parent's top left, as of the last layout. */
    public float x() { return boundsX; }
    public float y() { return boundsY; }
    public float width() { return boundsWidth; }
    public float height() { return boundsHeight; }

    /**
     * Marks this element as needing a new layout. Its ancestors are marked too, because a size change can move
     * them. Call it from custom elements whenever something that affects measurement changes.
     */
    public void markLayoutDirty() {
        for (Element<?> node = this; node != null && !node.layoutDirtyAndCacheCleared(); node = node.parent) {
            node.layoutDirty = true;
            node.clearMeasureCache();
        }
        if (root != null) root.layoutChanged();
    }

    private boolean layoutDirtyAndCacheCleared() {
        return layoutDirty && cachedConstraintsA == null && cachedConstraintsB == null;
    }

    private void clearMeasureCache() {
        cachedConstraintsA = null;
        cachedConstraintsB = null;
        cachedSizeA = null;
        cachedSizeB = null;
    }

    /**
     * Measures the element within constraints. Applies its own size settings and padding, and measures content with
     * {@link #measureContent}. Results are cached until {@link #markLayoutDirty} is called.
     */
    @Override
    public final Size measure(Constraints constraints) {
        if (constraints.equals(cachedConstraintsA)) return cachedSizeA;
        if (constraints.equals(cachedConstraintsB)) return cachedSizeB;
        syncStylePadding();
        Constraints own = BoxSizing.ownConstraints(layout, constraints);
        Constraints content = BoxSizing.contentConstraints(own, layout.padding());
        Size contentSize = measureContent(content);
        Size size = BoxSizing.finish(layout, own, contentSize);
        if (cacheSlotA) {
            cachedConstraintsA = constraints;
            cachedSizeA = size;
        } else {
            cachedConstraintsB = constraints;
            cachedSizeB = size;
        }
        cacheSlotA = !cacheSlotA;
        return size;
    }

    /** Positions the element and lays out its children. Called by the parent's layout. */
    @Override
    public final void place(float x, float y, float width, float height) {
        boolean moved = !placed || x != boundsX || y != boundsY || width != boundsWidth || height != boundsHeight;
        boundsX = x;
        boundsY = y;
        boundsWidth = width;
        boundsHeight = height;
        placed = true;
        if (moved || layoutDirty) {
            Insets padding = layout.padding();
            float innerWidth = Math.max(0, width - padding.horizontal());
            float innerHeight = Math.max(0, height - padding.vertical());
            arrangeContent(padding.left(), padding.top(), innerWidth, innerHeight);
            arrangeAbsoluteChildren(width, height);
        }
        layoutDirty = false;
    }

    private void arrangeAbsoluteChildren(float width, float height) {
        for (Element<?> child : children) {
            if (child.layout.position() == Position.ABSOLUTE && child.layout.visibility() != Visibility.GONE) {
                AbsoluteLayout.place(child, width, height);
            }
        }
    }

    /** Uses the style's padding unless padding was set on the element itself. */
    private void syncStylePadding() {
        if (paddingSetExplicitly || mainStyle.isUnstyled()) return;
        Theme current = effectiveTheme();
        if (current == null) return;
        Insets fromStyle = mainStyle.resolve(current, states()).paddingOr(Insets.NONE);
        if (!fromStyle.equals(layout.padding())) layout.setPadding(fromStyle);
    }

    @Override
    public float baseline() {
        float offset = contentBaseline();
        return Float.isNaN(offset) ? Float.NaN : layout.padding().top() + offset;
    }

    // Default stack layout for elements that hold children but have no layout of their own.
    private static final StackLayout DEFAULT_STACK = new StackLayout();

    /**
     * Measures the content box: the size the element needs inside its padding. The default layers children like a
     * stack. Leaf elements return their intrinsic size, clamped to {@code constraints}.
     */
    protected Size measureContent(Constraints constraints) {
        return DEFAULT_STACK.measure(children, constraints);
    }

    /** Positions children inside the content box at (x, y). The default layers them like a stack. */
    protected void arrangeContent(float x, float y, float width, float height) {
        DEFAULT_STACK.arrange(children, x, y, width, height);
    }

    /** Distance from the top of the content box to the first text baseline, or NaN. For baseline alignment. */
    protected float contentBaseline() {
        return Float.NaN;
    }

    // ============================================================================================================
    // Appearance

    /** Edits this element's style. Only the properties you set change; the rest come from the theme. */
    public S style(Consumer<StyleSet.Builder> edit) {
        mainStyle.editOverride(edit);
        return styleChanged();
    }

    /** Replaces this element's style overrides. */
    public S style(StyleSet overrides) {
        mainStyle.setOverride(overrides);
        return styleChanged();
    }

    /** Styles this element as another slot, for example {@code Slots.CARD} on a plain box. */
    public S styleSlot(Slot slot) {
        mainStyle.setSlot(slot);
        return styleChanged();
    }

    /**
     * The font this element's style gives to text inside it, or null. A button's style sets its label font this
     * way, and {@code Text} uses the nearest ancestor's font when it has none of its own.
     */
    public TextStyle contentFont() {
        if (mainStyle.isUnstyled()) return null;
        Theme current = effectiveTheme();
        return current == null ? null : mainStyle.resolve(current, states()).font();
    }

    /** The main style part, for custom elements that paint it themselves. */
    protected StylePart mainStyle() {
        return mainStyle;
    }

    private S styleChanged() {
        if (!paddingSetExplicitly) markLayoutDirty();
        return self();
    }

    /** Uses another theme for this element and everything inside it. */
    public S theme(Theme value) {
        theme = value;
        markLayoutDirty();
        return self();
    }

    /** The theme set on this element itself, or null. */
    Theme ownTheme() {
        return theme;
    }

    /** The theme in effect here: this element's own, else the nearest ancestor's, else the root's. */
    public Theme effectiveTheme() {
        for (Element<?> node = this; node != null; node = node.parent) {
            if (node.theme != null) return node.theme;
        }
        return root != null ? root.theme() : null;
    }

    /** Fades this element and its content. Does not affect layout. */
    public S opacity(float value) {
        if (!(value >= 0 && value <= 1)) throw new IllegalArgumentException("Opacity must be in [0, 1]");
        opacity = value;
        return self();
    }

    /** Scales this element and its content about its centre. Does not affect layout. */
    public S scale(float value) {
        if (!(value > 0 && Float.isFinite(value))) throw new IllegalArgumentException("Scale must be positive");
        scale = value;
        return self();
    }

    /** Moves this element and its content visually. Does not affect layout. */
    public S translate(float x, float y) {
        if (!Float.isFinite(x) || !Float.isFinite(y)) throw new IllegalArgumentException("Translation must be finite");
        translateX = x;
        translateY = y;
        return self();
    }

    public S translateX(float x) { return translate(x, translateY); }
    public S translateY(float y) { return translate(translateX, y); }

    /** Clips children to this element's box. Scroll containers always clip. */
    public S clip(boolean value) {
        clipContent = value;
        return self();
    }

    public float opacity() { return opacity; }
    public float scale() { return scale; }
    public float translationX() { return translateX; }
    public float translationY() { return translateY; }

    boolean clipsContent() {
        return clipContent || clipsChildren();
    }

    /** Override to always clip children, as scroll views do. */
    protected boolean clipsChildren() {
        return false;
    }

    /**
     * Called on each ancestor when keyboard focus moves to a descendant, so scroll views can bring it into view.
     */
    protected void revealDescendant(Element<?> descendant) {}

    /** Scroll offset of the content, subtracted from children's positions. Scroll views override it. */
    protected float scrollOffsetX() {
        return 0;
    }

    protected float scrollOffsetY() {
        return 0;
    }

    // ============================================================================================================
    // Interaction

    /** Runs when the element is clicked with the primary button, or activated with Enter or Space while focused. */
    public S onClick(Runnable handler) {
        clickHandler = handler;
        if (focusable == null && handler != null) focusable = true;
        return self();
    }

    /** Runs on a secondary (right) click, with the pointer position. Use it to open context menus. */
    public S onRightClick(Consumer<PointerEvent> handler) {
        secondaryClickHandler = handler;
        return self();
    }

    /** Handles keys while this element or one inside it has focus. */
    public S onKeyPress(KeyHandler handler) {
        keyHandler = handler;
        return self();
    }

    public S disabled(boolean value) {
        if (disabled == value) return self();
        disabled = value;
        if (value && root != null) root.elementDisabled(this);
        return self();
    }

    public S enabled(boolean value) {
        return disabled(!value);
    }

    /** Follows an observable: disabled while it is true. */
    public S disabled(Observable<Boolean> value) {
        return watch(value, this::disabled);
    }

    /** True when this element or an ancestor is disabled. */
    public boolean isDisabled() {
        for (Element<?> node = this; node != null; node = node.parent) {
            if (node.disabled) return true;
        }
        return false;
    }

    /** Whether Tab can move focus here. Clickable elements and controls are focusable by default. */
    public S focusable(boolean value) {
        focusable = value;
        return self();
    }

    public boolean isFocusable() {
        return focusable != null ? focusable : defaultFocusable();
    }

    /** Controls override this to be focusable without configuration. */
    protected boolean defaultFocusable() {
        return false;
    }

    /** Lets the pointer pass through this element to whatever is beneath. For decorations. */
    public S pointerTransparent(boolean value) {
        pointerTransparent = value;
        return self();
    }

    boolean isPointerTransparent() {
        return pointerTransparent;
    }

    /** The cursor shown while hovering this element. */
    public S cursor(CursorKind kind) {
        cursor = kind;
        return self();
    }

    /** The cursor for this element: its own setting, a pointer when clickable, or null to defer to ancestors. */
    protected CursorKind cursorKind() {
        if (cursor != null) return cursor;
        if (clickHandler != null) return isDisabled() ? CursorKind.DEFAULT : CursorKind.POINTER;
        return null;
    }

    /** Shows a tooltip after the pointer rests on the element. */
    public S tooltip(String title) {
        return tooltip(() -> title, null);
    }

    public S tooltip(String title, String detail) {
        return tooltip(() -> title, detail == null ? null : () -> detail);
    }

    /** A tooltip whose text is computed when it is shown, for live values. */
    public S tooltip(Supplier<String> title, Supplier<String> detail) {
        tooltip = title == null ? null : new Tooltip(title, detail);
        return self();
    }

    Tooltip tooltipContent() {
        return tooltip;
    }

    /** The name narrators read for this element. Defaults to the element's visible text where it has one. */
    public S label(String value) {
        accessibleLabel = value;
        return self();
    }

    /** The narration of this element: label, role and value, for screen readers. */
    public String narration() {
        String label = accessibleLabel != null ? accessibleLabel : defaultLabel();
        String role = narrationRole();
        String value = narrationValue();
        StringBuilder text = new StringBuilder();
        if (label != null && !label.isEmpty()) text.append(label);
        if (role != null) text.append(text.isEmpty() ? "" : ", ").append(role);
        if (value != null && !value.isEmpty()) text.append(text.isEmpty() ? "" : ", ").append(value);
        if (isDisabled()) text.append(text.isEmpty() ? "" : ", ").append("disabled");
        return text.toString();
    }

    /** The visible text that names this element, such as a button's label. */
    protected String defaultLabel() {
        return null;
    }

    /** What kind of control this is, such as "button" or "switch". Null for plain elements. */
    protected String narrationRole() {
        return clickHandler != null ? "button" : null;
    }

    /** The current value, such as "on" or "42 percent". */
    protected String narrationValue() {
        return null;
    }

    /** Active {@link InteractionState} bits: hover, press and focus from the root, the rest from the element. */
    public int states() {
        int states = ownStates | rootStates;
        if (isDisabled()) states |= InteractionState.DISABLED.bit();
        return states;
    }

    public boolean isHovered() { return InteractionState.HOVERED.in(rootStates); }
    public boolean isPressed() { return InteractionState.PRESSED.in(rootStates); }

    /** True while this element has focus, whether or not the focus ring shows. */
    public boolean isFocused() { return root != null && root.focused() == this; }

    /** Sets or clears an element-owned state: SELECTED, CHECKED or ERROR. */
    protected void setState(InteractionState state, boolean on) {
        ownStates = on ? ownStates | state.bit() : ownStates & ~state.bit();
    }

    void setRootState(InteractionState state, boolean on) {
        int before = rootStates;
        rootStates = on ? rootStates | state.bit() : rootStates & ~state.bit();
        if (before != rootStates) {
            if (state == InteractionState.HOVERED) onHoverChanged(on);
        }
    }

    /**
     * The pointer position in this element's own coordinates, for hover effects within an element, such as
     * highlighting one segment of a bar. NaN when the element is not attached.
     */
    protected float pointerX() {
        return root == null ? Float.NaN : (root.pointerX() - paintedLeft) / paintedScaleX;
    }

    protected float pointerY() {
        return root == null ? Float.NaN : (root.pointerY() - paintedTop) / paintedScaleY;
    }

    /** Moves keyboard focus here, if attached. */
    public void requestFocus() {
        if (root != null) root.focus(this, false);
    }

    // Input hooks. Coordinates in events are relative to this element. Return true to consume.

    /**
     * The primary or secondary button went down on this element or one inside it that did not consume it.
     * Returning true captures the pointer: this element then receives drags and the release, even outside it.
     * The default captures when the element is clickable.
     */
    protected boolean onPointerDown(PointerEvent event) {
        return event.isPrimary() && clickHandler != null || event.isSecondary() && secondaryClickHandler != null;
    }

    /** The pointer moved while this element holds the capture. */
    protected void onPointerDrag(PointerEvent event) {}

    /**
     * The button was released while this element holds the capture. {@code inside} tells whether the release
     * happened over the element. The default fires the click handler for a primary click released inside.
     */
    protected void onPointerUp(PointerEvent event, boolean inside) {
        if (!inside || isDisabled()) return;
        if (event.isPrimary() && clickHandler != null) {
            if (root != null) root.playClickSound(this);
            clickHandler.run();
        } else if (event.isSecondary() && secondaryClickHandler != null) {
            secondaryClickHandler.accept(event);
        }
    }

    /** A wheel or trackpad scroll over this element. */
    protected boolean onScroll(ScrollEvent event) {
        return false;
    }

    /**
     * A key press while this element or a descendant has focus. The default runs the {@link #onKeyPress} handler,
     * then activates clickable elements on Enter or Space.
     */
    protected boolean onKey(KeyPress key) {
        if (keyHandler != null && keyHandler.handle(key)) return true;
        if (key.isActivation() && clickHandler != null && isFocused() && !isDisabled()) {
            if (root != null) root.playClickSound(this);
            clickHandler.run();
            return true;
        }
        return false;
    }

    /** A typed character while this element has focus. */
    protected boolean onCharacter(int codepoint) {
        return false;
    }

    protected void onHoverChanged(boolean hovered) {}

    protected void onFocusChanged(boolean focused) {}

    /** True for elements that take typed text, so the platform's text input turns on while they are focused. */
    protected boolean acceptsTextInput() {
        return false;
    }

    /** Plays the theme's click sound, if the theme enables interaction sounds. Call it when a control activates. */
    protected void playClickSound() {
        if (root != null) root.playClickSound(this);
    }

    /** Fires the click handler as if the element was clicked. For components that activate in other ways. */
    protected void performClick() {
        if (clickHandler != null && !isDisabled()) clickHandler.run();
    }

    protected boolean hasClickHandler() {
        return clickHandler != null;
    }

    // ============================================================================================================
    // Painting

    /**
     * Paints the element beneath its children. The default paints the main style's box. Override to draw your own
     * content; call {@code super.paint(context)} first to keep the styled box.
     */
    protected void paint(PaintContext context) {
        if (!mainStyle.isUnstyled()) mainStyle.paintBox(context, context.bounds());
    }

    /** Paints above the children, for overlays such as scroll bars. */
    protected void paintOverChildren(PaintContext context) {}

    /**
     * Updates the main style for this frame. Called by the root before {@link #paint}. When the new style changes
     * a property that affects layout, its font or padding, the element is laid out again.
     */
    void updateStyle(Theme theme, UiRoot motion) {
        if (mainStyle.isUnstyled()) return;
        Style before = mainStyle.target();
        Style after = mainStyle.update(theme, states(), motion);
        if (before != after && (!Objects.equals(before.font(), after.font()) || !Objects.equals(before.padding(), after.padding()))) {
            markLayoutDirty();
        }
    }

    // ============================================================================================================
    // State and lifecycle

    /**
     * Calls {@code consumer} with the observable's value now and whenever it changes, while this element is
     * attached. Checked once per frame before layout, so several changes in one frame cause one call.
     */
    public <T> S watch(Observable<T> observable, Consumer<? super T> consumer) {
        addWatch(new Watch<>(Objects.requireNonNull(observable), null, Objects.requireNonNull(consumer)));
        return self();
    }

    /**
     * Like {@link #watch(Observable, Consumer)} for a plain getter: compares the value once per frame with
     * {@link Object#equals} and calls {@code consumer} when it differs. The getter must be cheap.
     */
    public <T> S watch(Supplier<T> getter, Consumer<? super T> consumer) {
        addWatch(new Watch<>(null, Objects.requireNonNull(getter), Objects.requireNonNull(consumer)));
        return self();
    }

    private void addWatch(Watch<?> watch) {
        if (watches == null) watches = new ArrayList<>(1);
        watches.add(watch);
        watch.check(true);
        setWantsFrames(true);
    }

    /**
     * Subscribes {@code listener} while this element is attached: the subscription opens on attach and closes on
     * detach, and opens again if the element is attached again, for example when the player returns to a screen.
     * Prefer {@link #watch} for updating the element itself; use this to react immediately to every change.
     */
    public <T> S subscribe(Observable<T> observable, Consumer<? super T> listener) {
        SubscriptionRequest<T> request = new SubscriptionRequest<>(Objects.requireNonNull(observable), Objects.requireNonNull(listener));
        if (subscriptionRequests == null) subscriptionRequests = new ArrayList<>(1);
        subscriptionRequests.add(request);
        if (root != null) openSubscription(request);
        return self();
    }

    private <T> void openSubscription(SubscriptionRequest<T> request) {
        if (subscriptions == null) subscriptions = new ArrayList<>(1);
        subscriptions.add(request.observable().subscribe(request.listener()));
    }

    private record SubscriptionRequest<T>(Observable<T> observable, Consumer<? super T> listener) {}

    /**
     * Plays an animation on this element's interface clock, sending each frame's value to {@code property}, for
     * example {@code element::opacity}. The playback stops when the element detaches.
     */
    public Playback play(Animation animation, DoubleConsumer property) {
        Playback playback = new Playback(animation, property);
        if (playbacks == null) playbacks = new ArrayList<>(1);
        playbacks.add(playback);
        setWantsFrames(true);
        return playback;
    }

    /** Asks the root to call {@link #onFrame()} every frame while attached. */
    protected void setWantsFrames(boolean value) {
        if (wantsFrames == value) return;
        wantsFrames = value;
        if (root != null) {
            if (value) root.registerFrameElement(this);
            else root.unregisterFrameElement(this);
        }
    }

    /**
     * Runs every frame before layout for elements that asked with {@link #setWantsFrames}. The default checks
     * watches and advances playbacks. Override to poll live values; call {@code super.onFrame()}.
     */
    protected void onFrame() {
        if (watches != null) {
            for (int i = 0; i < watches.size(); i++) watches.get(i).check(false);
        }
        if (playbacks != null && root != null) {
            for (int i = playbacks.size() - 1; i >= 0; i--) {
                if (!playbacks.get(i).update(root)) playbacks.remove(i);
            }
        }
    }

    final void attach(UiRoot newRoot) {
        if (root == newRoot) return;
        root = newRoot;
        if (wantsFrames) root.registerFrameElement(this);
        if (watches != null) {
            for (Watch<?> watch : watches) watch.check(true);
        }
        if (subscriptionRequests != null) {
            for (SubscriptionRequest<?> request : subscriptionRequests) openSubscription(request);
        }
        for (Element<?> child : children) child.attach(newRoot);
        markLayoutDirty();
        onAttach();
    }

    final void detach() {
        if (root == null) return;
        onDetach();
        for (Element<?> child : children) child.detach();
        if (subscriptions != null) {
            for (Subscription subscription : subscriptions) subscription.close();
            subscriptions.clear();
        }
        if (playbacks != null) {
            for (Playback playback : playbacks) playback.cancel();
            playbacks.clear();
        }
        root.elementDetached(this);
        if (wantsFrames) root.unregisterFrameElement(this);
        rootStates = 0;
        root = null;
    }

    /** Called after the element joins a live interface. */
    protected void onAttach() {}

    /** Called before the element leaves a live interface. Release anything acquired in {@link #onAttach}. */
    protected void onDetach() {}

    /** A watched value and the version or value last delivered. */
    private static final class Watch<T> {
        private final Observable<T> observable;
        private final Supplier<T> getter;
        private final Consumer<? super T> consumer;
        private long lastVersion = Long.MIN_VALUE;
        private Object lastValue;
        private boolean delivered;

        Watch(Observable<T> observable, Supplier<T> getter, Consumer<? super T> consumer) {
            this.observable = observable;
            this.getter = getter;
            this.consumer = consumer;
        }

        void check(boolean force) {
            if (observable != null) {
                long version = observable.version();
                if (force || version != lastVersion) {
                    lastVersion = version;
                    consumer.accept(observable.get());
                }
                return;
            }
            T value = getter.get();
            if (force || !delivered || !Objects.equals(value, lastValue)) {
                delivered = true;
                lastValue = value;
                consumer.accept(value);
            }
        }
    }
}
