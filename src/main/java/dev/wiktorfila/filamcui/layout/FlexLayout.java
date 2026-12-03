package dev.wiktorfila.filamcui.layout;

import dev.wiktorfila.filamcui.geometry.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The row and column layout: a practical subset of CSS flexbox.
 *
 * <h2>Algorithm</h2>
 * <ol>
 *   <li><b>Base sizes.</b> Each in-flow child gets a base size along the main axis: its {@code basis} when set,
 *   otherwise its measured size. Children measure with the cross axis limited to the container, and tight to
 *   it when they stretch into a container of known cross size, so wrapping text measures at its final width.</li>
 *   <li><b>Lines.</b> Without wrapping, all children share one line. With wrapping, a new line starts whenever the
 *   next child would not fit.</li>
 *   <li><b>Flexible lengths.</b> On each line, positive free space goes to children with {@code grow}, in
 *   proportion to it. Negative free space is taken from children with {@code shrink}, in proportion to
 *   shrink times base size, so large children give up more. A child that hits its minimum or maximum is frozen
 *   at that limit and the rest is redistributed, like CSS's "resolve flexible lengths" loop. Children that grow
 *   shrink before the others (see below).</li>
 *   <li><b>Cross sizes.</b> Children measure again at their final main size. A line is as tall (in a row) as its
 *   tallest child, or as the container when there is only one line and the container's cross size is fixed.
 *   Stretching children are then measured tight to the line.</li>
 *   <li><b>Placement.</b> {@code justify} distributes leftover main space, {@code alignItems} or a child's
 *   {@code alignSelf} places it across its line, and {@code alignContent} distributes lines.</li>
 * </ol>
 *
 * <p>Margins are added around children and are never collapsed. {@code gap} is the space between children on a
 * line, {@code crossGap} the space between lines. Children positioned absolutely or marked GONE are skipped.
 *
 * <h2>Defaults</h2>
 * Columns stretch children across their width. Rows centre children vertically, because labels, icons and
 * controls usually sit on a shared centre line. Change either with {@link #setAlignItems}.
 *
 * <h2>Differences from CSS</h2>
 * No reversed directions, no auto margins and almost no automatic minimum size: a child's minimum is its
 * {@code minWidth} or {@code minHeight}, or zero, so text in a row wraps instead of forcing the row wider. The one
 * exception is a child that {@linkplain LayoutNode#keepsContentHeight() keeps its content height} in a column,
 * such as text. Controls that must not shrink set {@code shrink(0)}.
 *
 * <p>When a line is too long, children that {@code grow} shrink first, and the others only once those reach their
 * minimums. In CSS every child would shrink together, so a fixed header above a growing scroll view would lose a
 * little height whenever the content overflowed; here {@code column(header, scroll(content).grow(1))} keeps the
 * header whole without extra settings.
 */
public final class FlexLayout {
    private final Axis axis;
    private Justify justify = Justify.START;
    private Align alignItems;
    private Justify alignContent = Justify.START;
    private boolean wrap;
    private float gap;
    private float crossGap;

    // Reused between the measuring and placing steps of one call. Allocated per call: layout only runs when
    // something changed, so this is not a per-frame cost.
    private final float[] spacing = new float[1];

    public FlexLayout(Axis axis) {
        this.axis = Objects.requireNonNull(axis);
        this.alignItems = axis == Axis.HORIZONTAL ? Align.CENTER : Align.STRETCH;
    }

    public Axis axis() { return axis; }
    public Justify justify() { return justify; }
    public Align alignItems() { return alignItems; }
    public Justify alignContent() { return alignContent; }
    public boolean wrap() { return wrap; }
    public float gap() { return gap; }
    public float crossGap() { return crossGap; }

    public void setJustify(Justify value) { justify = Objects.requireNonNull(value); }
    public void setAlignItems(Align value) { alignItems = Objects.requireNonNull(value); }
    public void setAlignContent(Justify value) { alignContent = Objects.requireNonNull(value); }
    public void setWrap(boolean value) { wrap = value; }

    public void setGap(float value) {
        if (!(value >= 0 && Float.isFinite(value))) throw new IllegalArgumentException("Gap must be non-negative");
        gap = value;
    }

    public void setCrossGap(float value) {
        if (!(value >= 0 && Float.isFinite(value))) throw new IllegalArgumentException("Gap must be non-negative");
        crossGap = value;
    }

    /** The content size the children need within the content-box constraints. Does not move children. */
    public Size measure(List<? extends LayoutNode> children, Constraints content) {
        return run(children, content, false, 0, 0);
    }

    /** Positions the children inside a content box at (x, y) of the given size. */
    public void arrange(List<? extends LayoutNode> children, float x, float y, float width, float height) {
        run(children, Constraints.tight(width, height), true, x, y);
    }

    /** Per-child working values for one layout run. */
    private static final class Item {
        LayoutNode node;
        float marginMainStart;
        float marginMainEnd;
        float marginCrossStart;
        float marginCrossEnd;
        float minMain;
        float maxMain;
        float minCross;
        float maxCross;
        boolean crossAuto;
        Align align;
        float baseSize;
        float hypotheticalSize;
        float target;
        boolean frozen;
        /** Held at its size while growing siblings shrink first. */
        boolean heldBack;
        /** Sign of the clamping correction in the current flex iteration: +1 hit minimum, -1 hit maximum. */
        float violation;
        float crossSize;
        float baseline;

        float marginMain() { return marginMainStart + marginMainEnd; }
        float marginCross() { return marginCrossStart + marginCrossEnd; }
    }

    private Size run(List<? extends LayoutNode> children, Constraints constraints, boolean place, float originX, float originY) {
        List<Item> items = collect(children, constraints);
        float maxMain = constraints.maxMain(axis);
        float maxCross = constraints.maxCross(axis);
        boolean crossTight = constraints.minCross(axis) == maxCross;

        // Step 1: base and hypothetical main sizes.
        for (Item item : items) {
            float basis = item.node.layoutProperties().basis().resolve(maxMain);
            if (!Float.isNaN(basis)) {
                item.baseSize = basis;
            } else {
                // Content that keeps its height is measured without the column's limit, so its minimum is its
                // real height rather than whatever space happens to be left.
                boolean keepsHeight = axis == Axis.VERTICAL && item.node.keepsContentHeight();
                float measureLimit = keepsHeight ? Constraints.INFINITE : maxMain;
                Size measured = item.node.measure(itemConstraints(item, Float.NaN, measureLimit, maxCross, crossTight));
                item.baseSize = axis.main(measured);
                if (keepsHeight) item.minMain = Math.max(item.minMain, item.baseSize);
            }
            item.hypotheticalSize = Math.clamp(item.baseSize, item.minMain, item.maxMain);
        }

        // Step 2: lines.
        List<int[]> lines = breakLines(items, maxMain);

        // Steps 3 and 4: flexible lengths and cross sizes, line by line.
        float[] lineCross = new float[lines.size()];
        float[] lineUsedMain = new float[lines.size()];
        float contentMain = 0;
        for (int l = 0; l < lines.size(); l++) {
            int start = lines.get(l)[0];
            int end = lines.get(l)[1];
            float natural = outerHypotheticalSum(items, start, end);
            boolean mainTight = constraints.minMain(axis) == maxMain;
            // A container of known size (always the case while placing) distributes all of it. A loosely
            // constrained container takes its natural size and shrinks children only when that does not fit.
            float space = place || mainTight ? maxMain : Math.min(natural, maxMain);
            resolveFlexibleLengths(items, start, end, space);
            lineUsedMain[l] = outerTargetSum(items, start, end);
            contentMain = Math.max(contentMain, lineUsedMain[l]);
            lineCross[l] = measureCrossSizes(items, start, end, maxMain, maxCross, crossTight);
        }

        // A single line in a container of known cross size is as large as the container, like CSS.
        if (lines.size() == 1 && crossTight) {
            lineCross[0] = maxCross;
        }

        float contentCross = 0;
        for (float cross : lineCross) contentCross += cross;
        contentCross += crossGap * Math.max(0, lines.size() - 1);

        if (place) {
            placeLines(items, lines, lineCross, lineUsedMain, maxMain, maxCross, originX, originY);
        }
        float width = axis == Axis.HORIZONTAL ? contentMain : contentCross;
        float height = axis == Axis.HORIZONTAL ? contentCross : contentMain;
        return constraints.clamp(width, height);
    }

    private List<Item> collect(List<? extends LayoutNode> children, Constraints constraints) {
        List<Item> items = new ArrayList<>(children.size());
        float maxMain = constraints.maxMain(axis);
        float maxCross = constraints.maxCross(axis);
        for (LayoutNode child : children) {
            LayoutProperties properties = child.layoutProperties();
            if (!properties.inFlow()) continue;
            Item item = new Item();
            item.node = child;
            Insets margin = properties.margin();
            boolean row = axis == Axis.HORIZONTAL;
            item.marginMainStart = row ? margin.left() : margin.top();
            item.marginMainEnd = row ? margin.right() : margin.bottom();
            item.marginCrossStart = row ? margin.top() : margin.left();
            item.marginCrossEnd = row ? margin.bottom() : margin.right();
            item.minMain = resolve(row ? properties.minWidth() : properties.minHeight(), maxMain, 0);
            item.maxMain = Math.max(item.minMain, resolve(row ? properties.maxWidth() : properties.maxHeight(), maxMain, Constraints.INFINITE));
            item.minCross = resolve(row ? properties.minHeight() : properties.minWidth(), maxCross, 0);
            item.maxCross = Math.max(item.minCross, resolve(row ? properties.maxHeight() : properties.maxWidth(), maxCross, Constraints.INFINITE));
            // Stretching applies to children without an explicit cross size. Children with an aspect ratio stretch too,
            // and their main size follows from the ratio.
            item.crossAuto = (row ? properties.height() : properties.width()).isAuto();
            Align self = properties.alignSelf();
            item.align = self != null ? self : alignItems;
            if (item.align == Align.BASELINE && !row) item.align = Align.START;
            items.add(item);
        }
        return items;
    }

    private static float resolve(Length length, float basis, float fallback) {
        float value = length.resolve(basis);
        return Float.isNaN(value) ? fallback : value;
    }

    /**
     * Constraints for measuring one child. {@code mainSize} is NaN while working out base sizes, when the main
     * axis is loose, and the final main size afterwards, when it is tight.
     */
    private Constraints itemConstraints(Item item, float mainSize, float maxMain, float maxCross, boolean crossTight) {
        float availableMain = Math.max(0, maxMain - item.marginMain());
        float availableCross = Math.max(0, maxCross - item.marginCross());
        float minMain = Float.isNaN(mainSize) ? 0 : mainSize;
        float maxMainForItem = Float.isNaN(mainSize) ? availableMain : mainSize;
        float minCross = 0;
        if (item.align == Align.STRETCH && item.crossAuto && crossTight) {
            // Stretching into a container whose cross size is known: measure at the final cross size so that
            // content such as wrapping text reports the height it will really have.
            minCross = Math.clamp(availableCross, item.minCross, item.maxCross);
            availableCross = minCross;
        }
        return Constraints.of(axis, minMain, maxMainForItem, minCross, Math.max(minCross, availableCross));
    }

    private List<int[]> breakLines(List<Item> items, float maxMain) {
        List<int[]> lines = new ArrayList<>();
        if (!wrap || !Float.isFinite(maxMain) || items.isEmpty()) {
            lines.add(new int[]{0, items.size()});
            return lines;
        }
        int start = 0;
        float used = 0;
        for (int i = 0; i < items.size(); i++) {
            Item item = items.get(i);
            float outer = item.hypotheticalSize + item.marginMain();
            float needed = i == start ? outer : used + gap + outer;
            if (i > start && needed > maxMain) {
                lines.add(new int[]{start, i});
                start = i;
                used = outer;
            } else {
                used = needed;
            }
        }
        lines.add(new int[]{start, items.size()});
        return lines;
    }

    private float outerHypotheticalSum(List<Item> items, int start, int end) {
        float sum = 0;
        for (int i = start; i < end; i++) sum += items.get(i).hypotheticalSize + items.get(i).marginMain();
        return sum + gap * Math.max(0, end - start - 1);
    }

    private float outerTargetSum(List<Item> items, int start, int end) {
        float sum = 0;
        for (int i = start; i < end; i++) sum += items.get(i).target + items.get(i).marginMain();
        return sum + gap * Math.max(0, end - start - 1);
    }

    /**
     * CSS's "resolve flexible lengths". Distributes free space by grow or shrink factors, then freezes children
     * that would cross their minimum or maximum and repeats with the rest until nothing changes.
     *
     * <p>One deliberate difference: when a line is too long and some of its children grow, those children shrink
     * first. A child that grows is the flexible region of its line, such as the scrolling body under a fixed
     * header, so it gives space back before the header does. The other children shrink only once the growing ones
     * reach their minimums.
     */
    private void resolveFlexibleLengths(List<Item> items, int start, int end, float space) {
        float hypotheticalSum = outerHypotheticalSum(items, start, end);
        boolean growing = hypotheticalSum < space;

        boolean anyGrowingChild = false;
        for (int i = start; i < end; i++) {
            Item item = items.get(i);
            float factor = growing ? item.node.layoutProperties().grow() : item.node.layoutProperties().shrink();
            boolean inflexible = factor == 0
                || growing && item.baseSize > item.hypotheticalSize
                || !growing && item.baseSize < item.hypotheticalSize;
            item.frozen = inflexible || !Float.isFinite(space);
            item.heldBack = false;
            item.target = item.hypotheticalSize;
            if (!item.frozen && item.node.layoutProperties().grow() > 0) anyGrowingChild = true;
        }
        if (!Float.isFinite(space)) return;
        if (growing || !anyGrowingChild) {
            distribute(items, start, end, space, growing);
            return;
        }

        // Shrinking with growing children: hold the others at their sizes while the growing ones shrink.
        for (int i = start; i < end; i++) {
            Item item = items.get(i);
            if (!item.frozen && item.node.layoutProperties().grow() == 0) {
                item.frozen = true;
                item.heldBack = true;
            }
        }
        distribute(items, start, end, space, false);
        float overflow = -space + gap * Math.max(0, end - start - 1);
        for (int i = start; i < end; i++) {
            Item item = items.get(i);
            overflow += item.target + item.marginMain();
            // The growing children are final; the held-back ones may still shrink.
            item.frozen = !item.heldBack;
        }
        if (overflow > 0) distribute(items, start, end, space, false);
    }

    /** The iterative part of resolving flexible lengths, over the children not yet frozen. */
    private void distribute(List<Item> items, int start, int end, float space, boolean growing) {
        float gaps = gap * Math.max(0, end - start - 1);
        float initialFree = space - gaps;
        for (int i = start; i < end; i++) {
            Item item = items.get(i);
            initialFree -= (item.frozen ? item.target : item.baseSize) + item.marginMain();
        }

        // Each iteration freezes at least one child, so the loop ends after at most one pass per child.
        for (int iteration = 0; iteration <= end - start; iteration++) {
            float remaining = space - gaps;
            float factorSum = 0;
            float scaledShrinkSum = 0;
            boolean anyUnfrozen = false;
            for (int i = start; i < end; i++) {
                Item item = items.get(i);
                remaining -= (item.frozen ? item.target : item.baseSize) + item.marginMain();
                if (!item.frozen) {
                    anyUnfrozen = true;
                    LayoutProperties properties = item.node.layoutProperties();
                    factorSum += growing ? properties.grow() : properties.shrink();
                    scaledShrinkSum += properties.shrink() * item.baseSize;
                }
            }
            if (!anyUnfrozen) break;
            // Factors that sum to less than one take only that fraction of the free space, so grow(0.5) on a
            // lone child fills half the space rather than all of it.
            if (factorSum < 1) {
                float limited = initialFree * factorSum;
                if (Math.abs(limited) < Math.abs(remaining)) remaining = limited;
            }

            float totalViolation = 0;
            for (int i = start; i < end; i++) {
                Item item = items.get(i);
                if (item.frozen) continue;
                LayoutProperties properties = item.node.layoutProperties();
                float unclamped;
                if (growing) {
                    unclamped = factorSum > 0 ? item.baseSize + remaining * properties.grow() / factorSum : item.baseSize;
                } else {
                    float scaled = properties.shrink() * item.baseSize;
                    unclamped = scaledShrinkSum > 0 ? item.baseSize - Math.abs(remaining) * scaled / scaledShrinkSum : item.baseSize;
                }
                float clamped = Math.clamp(unclamped, item.minMain, item.maxMain);
                totalViolation += clamped - unclamped;
                item.target = clamped;
                item.violation = Math.signum(clamped - unclamped);
            }

            for (int i = start; i < end; i++) {
                Item item = items.get(i);
                if (item.frozen) continue;
                // No violations: every size is final. Otherwise freeze the children whose correction points the
                // same way as the total, and redistribute among the rest.
                if (totalViolation == 0
                    || totalViolation > 0 && item.violation > 0
                    || totalViolation < 0 && item.violation < 0) {
                    item.frozen = true;
                }
            }
        }
    }

    /** Measures each child at its final main size and returns the line's cross size. */
    private float measureCrossSizes(List<Item> items, int start, int end, float maxMain, float maxCross, boolean crossTight) {
        float lineCross = 0;
        float maxAscent = 0;
        float maxDescent = 0;
        boolean hasBaseline = false;
        for (int i = start; i < end; i++) {
            Item item = items.get(i);
            Size measured = item.node.measure(itemConstraints(item, item.target, maxMain, maxCross, crossTight));
            item.crossSize = axis.cross(measured);
            item.baseline = item.node.baseline();
            float outerCross = item.crossSize + item.marginCross();
            lineCross = Math.max(lineCross, outerCross);
            if (item.align == Align.BASELINE && !Float.isNaN(item.baseline)) {
                hasBaseline = true;
                float ascent = item.marginCrossStart + item.baseline;
                maxAscent = Math.max(maxAscent, ascent);
                maxDescent = Math.max(maxDescent, outerCross - ascent);
            }
        }
        if (hasBaseline) lineCross = Math.max(lineCross, maxAscent + maxDescent);
        return lineCross;
    }

    private void placeLines(List<Item> items, List<int[]> lines, float[] lineCross, float[] lineUsedMain,
                            float mainSize, float crossSize, float originX, float originY) {
        float totalCross = crossGap * Math.max(0, lines.size() - 1);
        for (float cross : lineCross) totalCross += cross;
        float crossLeftover = crossSize - totalCross;

        // Stretching lines share the leftover cross space, which also lets stretching children grow with them.
        if (alignContent == Justify.STRETCH && crossLeftover > 0 && lines.size() > 1) {
            float extra = crossLeftover / lines.size();
            for (int l = 0; l < lineCross.length; l++) lineCross[l] += extra;
            crossLeftover = 0;
        }
        float crossPosition = lines.size() > 1 ? alignContent.distribute(crossLeftover, lines.size(), spacing) : 0;
        float betweenLines = lines.size() > 1 ? spacing[0] : 0;

        for (int l = 0; l < lines.size(); l++) {
            int start = lines.get(l)[0];
            int end = lines.get(l)[1];
            float lineSize = lineCross[l];
            float leftover = mainSize - lineUsedMain[l];
            float mainPosition = justify.distribute(leftover, end - start, spacing);
            float betweenItems = spacing[0];

            float maxAscent = 0;
            for (int i = start; i < end; i++) {
                Item item = items.get(i);
                if (item.align == Align.BASELINE && !Float.isNaN(item.baseline)) {
                    maxAscent = Math.max(maxAscent, item.marginCrossStart + item.baseline);
                }
            }

            for (int i = start; i < end; i++) {
                Item item = items.get(i);
                float itemCross = item.crossSize;
                if (item.align == Align.STRETCH && item.crossAuto) {
                    float stretched = Math.clamp(lineSize - item.marginCross(), item.minCross, item.maxCross);
                    if (stretched != itemCross) {
                        item.node.measure(Constraints.of(axis, item.target, item.target, stretched, stretched));
                        itemCross = stretched;
                    }
                }
                float crossOffset = switch (item.align) {
                    case CENTER -> item.marginCrossStart + (lineSize - item.marginCross() - itemCross) * 0.5f;
                    case END -> lineSize - item.marginCrossEnd - itemCross;
                    case BASELINE -> Float.isNaN(item.baseline)
                        ? item.marginCrossStart
                        : maxAscent - item.baseline;
                    default -> item.marginCrossStart;
                };
                float main = mainPosition + item.marginMainStart;
                float cross = crossPosition + crossOffset;
                if (axis == Axis.HORIZONTAL) {
                    item.node.place(originX + main, originY + cross, item.target, itemCross);
                } else {
                    item.node.place(originX + cross, originY + main, itemCross, item.target);
                }
                mainPosition += item.marginMain() + item.target + gap + betweenItems;
            }
            crossPosition += lineSize + crossGap + betweenLines;
        }
    }
}
