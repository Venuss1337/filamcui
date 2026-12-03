package dev.wiktorfila.filamcui.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.wiktorfila.filamcui.geometry.Insets;
import org.junit.jupiter.api.Test;

class GridAndBoxLayoutTest {
    private static final float EPSILON = 1e-4f;

    @Test
    void fixedAutoAndFlexibleColumnsShareTheWidth() {
        TestNode a = TestNode.box(10, 10);
        TestNode b = TestNode.box(25, 10);
        TestNode c = TestNode.box(5, 10);
        TestNode grid = TestNode.grid(a, b, c);
        grid.grid.setColumns(Track.fixed(30), Track.auto(), Track.flex(1));
        grid.grid.setColumnGap(5);
        grid.layoutLoose(200, 100);
        assertEquals(0, a.x, EPSILON);
        assertEquals(30, a.width, EPSILON);
        assertEquals(35, b.x, EPSILON);
        assertEquals(25, b.width, EPSILON);
        assertEquals(65, c.x, EPSILON);
        assertEquals(135, c.width, EPSILON);
        assertEquals(200, grid.width, EPSILON);
    }

    @Test
    void autoPlacementFlowsAroundSpansAndExplicitCells() {
        TestNode wide = TestNode.box(10, 10);
        wide.properties.setGridColumn(-1, 2);
        TestNode pinned = TestNode.box(10, 10);
        pinned.properties.setGridColumn(2, 1);
        pinned.properties.setGridRow(0, 1);
        TestNode next = TestNode.box(10, 10);
        TestNode last = TestNode.box(10, 10);
        TestNode grid = TestNode.grid(wide, pinned, next, last);
        grid.grid.setColumns(Track.equal(3));
        grid.layout(90, 100);
        assertEquals(0, wide.x, EPSILON);
        assertEquals(60, wide.width, EPSILON);
        assertEquals(60, pinned.x, EPSILON);
        assertEquals(0, pinned.y, EPSILON);
        assertEquals(0, next.x, EPSILON);
        assertEquals(10, next.y, EPSILON);
        assertEquals(30, last.x, EPSILON);
    }

    @Test
    void responsiveColumnsFitAsManyAsTheWidthAllows() {
        GridLayout layout = new GridLayout();
        layout.setResponsiveColumns(100);
        layout.setColumnGap(10);
        assertEquals(1, layout.columnCount(150));
        assertEquals(2, layout.columnCount(210));
        assertEquals(3, layout.columnCount(320));

        TestNode[] cards = new TestNode[4];
        for (int i = 0; i < cards.length; i++) cards[i] = TestNode.box(20, 30);
        TestNode grid = TestNode.grid(cards);
        grid.grid.setResponsiveColumns(100);
        grid.grid.setColumnGap(10);
        grid.grid.setRowGap(6);
        grid.layoutLoose(320, 500);
        assertEquals(100, cards[0].width, EPSILON);
        assertEquals(0, cards[3].x, EPSILON);
        assertEquals(36, cards[3].y, EPSILON);
    }

    @Test
    void rowsTakeTheTallestItemAndItemsAlignInTheirCells() {
        TestNode tall = TestNode.box(10, 40);
        TestNode centred = TestNode.box(10, 10);
        centred.properties.setAlignSelf(Align.CENTER);
        centred.properties.setJustifySelf(Align.END);
        TestNode grid = TestNode.grid(tall, centred);
        grid.grid.setColumns(Track.flex(1), Track.flex(1));
        grid.layoutLoose(100, 200);
        assertEquals(40, grid.height, EPSILON);
        assertEquals(15, centred.y, EPSILON);
        assertEquals(90, centred.x, EPSILON);
        assertEquals(10, centred.width, EPSILON);
    }

    @Test
    void ownSizeSettingsResolveAgainstTheParentAndMinimumBeatsMaximum() {
        LayoutProperties properties = new LayoutProperties();
        properties.setWidth(Length.percent(50));
        properties.setMinHeight(Length.fixed(30));
        properties.setMaxHeight(Length.fixed(20));
        Constraints own = BoxSizing.ownConstraints(properties, Constraints.loose(200, 100));
        assertEquals(100, own.minWidth(), EPSILON);
        assertEquals(100, own.maxWidth(), EPSILON);
        assertEquals(30, own.minHeight(), EPSILON);

        // The parent always wins: a fixed width larger than the offered space is reduced to it.
        properties.setWidth(Length.fixed(500));
        own = BoxSizing.ownConstraints(properties, Constraints.loose(200, 100));
        assertEquals(200, own.maxWidth(), EPSILON);

        // A percentage of an unlimited space behaves like automatic sizing.
        properties.setWidth(Length.percent(50));
        own = BoxSizing.ownConstraints(properties, Constraints.UNBOUNDED);
        assertEquals(Constraints.INFINITE, own.maxWidth());
    }

    @Test
    void aspectRatioDerivesTheFreeDimension() {
        TestNode image = TestNode.box(10, 10);
        image.properties.setAspectRatio(16f / 9f);
        TestNode column = TestNode.column(image);
        column.layout(160, 400);
        assertEquals(160, image.width, EPSILON);
        assertEquals(90, image.height, EPSILON);
    }

    @Test
    void absoluteChildrenStretchBetweenOffsetsOrFollowAnchors() {
        TestNode stretched = TestNode.box(5, 5);
        stretched.properties.setPosition(Position.ABSOLUTE);
        stretched.properties.setOffsets(10, 4, 10, Float.NaN);
        TestNode centred = TestNode.box(20, 10);
        centred.properties.setPosition(Position.ABSOLUTE);
        centred.properties.setAnchor(Anchor.CENTER);
        TestNode parent = TestNode.column(stretched, centred);
        parent.properties.setPadding(Insets.all(8));
        parent.layout(100, 50);
        assertEquals(10, stretched.x, EPSILON);
        assertEquals(80, stretched.width, EPSILON);
        assertEquals(4, stretched.y, EPSILON);
        assertEquals(40, centred.x, EPSILON);
        assertEquals(20, centred.y, EPSILON);
    }

    @Test
    void anchoredChildrenKeepTheirMarginFromTheAnchoredEdges() {
        // Regression: the anchor offset used margin.left - margin.right, which cancelled a uniform margin, so
        // corner panels with margin(8) touched the screen edges.
        TestNode topLeft = TestNode.box(20, 10);
        topLeft.properties.setPosition(Position.ABSOLUTE);
        topLeft.properties.setAnchor(Anchor.TOP_LEFT);
        topLeft.properties.setMargin(Insets.all(8));
        TestNode bottomRight = TestNode.box(20, 10);
        bottomRight.properties.setPosition(Position.ABSOLUTE);
        bottomRight.properties.setAnchor(Anchor.BOTTOM_RIGHT);
        bottomRight.properties.setMargin(Insets.all(8));
        TestNode centred = TestNode.box(20, 10);
        centred.properties.setPosition(Position.ABSOLUTE);
        centred.properties.setAnchor(Anchor.CENTER);
        centred.properties.setMargin(Insets.of(0, 0, 0, 10));
        TestNode parent = TestNode.column(topLeft, bottomRight, centred);
        parent.layout(100, 50);
        assertEquals(8, topLeft.x, EPSILON);
        assertEquals(8, topLeft.y, EPSILON);
        assertEquals(72, bottomRight.x, EPSILON);
        assertEquals(32, bottomRight.y, EPSILON);
        // Centred within the box left over after the margin: 10 + (100 - 10 - 20) / 2.
        assertEquals(45, centred.x, EPSILON);
        assertEquals(20, centred.y, EPSILON);
    }

    @Test
    void stackAlignsEachLayerAndTakesTheLargestSize() {
        TestNode back = TestNode.box(60, 30);
        TestNode badge = TestNode.box(10, 10);
        badge.properties.setJustifySelf(Align.END);
        badge.properties.setAlignSelf(Align.START);
        TestNode stack = new TestNode();
        stack.stack = new StackLayout();
        stack.children.add(back);
        stack.children.add(badge);
        stack.layoutLoose(200, 200);
        assertEquals(60, stack.width, EPSILON);
        assertEquals(50, badge.x, EPSILON);
        assertEquals(0, badge.y, EPSILON);
    }
}
