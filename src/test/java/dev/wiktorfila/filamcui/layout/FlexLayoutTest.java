package dev.wiktorfila.filamcui.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.wiktorfila.filamcui.geometry.Insets;
import org.junit.jupiter.api.Test;

class FlexLayoutTest {
    private static final float EPSILON = 1e-4f;

    @Test
    void rowPlacesChildrenWithGapAndJustification() {
        TestNode a = TestNode.box(20, 10);
        TestNode b = TestNode.box(30, 10);
        TestNode row = TestNode.row(a, b);
        row.flex.setGap(5);
        row.layout(100, 20);
        assertEquals(0, a.x, EPSILON);
        assertEquals(25, b.x, EPSILON);

        row.flex.setJustify(Justify.SPACE_BETWEEN);
        row.layout(100, 20);
        assertEquals(0, a.x, EPSILON);
        assertEquals(70, b.x, EPSILON);

        row.flex.setJustify(Justify.CENTER);
        row.layout(100, 20);
        assertEquals(22.5f, a.x, EPSILON);

        row.flex.setJustify(Justify.SPACE_EVENLY);
        row.flex.setGap(0);
        row.layout(110, 20);
        // 60 units of leftover space shared by three equal gaps.
        assertEquals(20, a.x, EPSILON);
        assertEquals(60, b.x, EPSILON);
    }

    @Test
    void rowsCentreChildrenVerticallyAndColumnsStretchThemByDefault() {
        TestNode small = TestNode.box(10, 4);
        TestNode row = TestNode.row(small);
        row.layout(50, 20);
        assertEquals(8, small.y, EPSILON);
        assertEquals(4, small.height, EPSILON);

        TestNode item = TestNode.box(10, 4);
        TestNode column = TestNode.column(item);
        column.layout(50, 20);
        assertEquals(50, item.width, EPSILON);
    }

    @Test
    void growSharesFreeSpaceAndFreezesChildrenAtTheirMaximum() {
        TestNode a = TestNode.box(10, 5).grow(1);
        TestNode b = TestNode.box(10, 5).grow(1);
        TestNode c = TestNode.box(10, 5).grow(2);
        b.properties.setMaxWidth(Length.fixed(15));
        TestNode row = TestNode.row(a, b, c);
        row.layout(100, 10);
        // b stops at 15. The remaining 85 units split 1:2 between a and c, from their bases of 10.
        assertEquals(15, b.width, EPSILON);
        float remaining = 100 - 15 - 20;
        assertEquals(10 + remaining / 3, a.width, EPSILON);
        assertEquals(10 + remaining * 2 / 3, c.width, EPSILON);
        assertEquals(100, a.width + b.width + c.width, EPSILON);
    }

    @Test
    void growFactorsBelowOneTakeOnlyThatFractionOfTheSpace() {
        TestNode half = TestNode.box(0, 5).grow(0.5f);
        TestNode row = TestNode.row(half);
        row.layout(100, 10);
        assertEquals(50, half.width, EPSILON);
    }

    @Test
    void shrinkIsProportionalToBaseSizeAndRespectsMinimums() {
        TestNode large = TestNode.box(100, 5);
        TestNode small = TestNode.box(50, 5);
        TestNode row = TestNode.row(large, small);
        row.layout(120, 10);
        // 30 units of overflow, taken 2:1 because shrink is scaled by base size.
        assertEquals(80, large.width, EPSILON);
        assertEquals(40, small.width, EPSILON);

        small.properties.setMinWidth(Length.fixed(48));
        TestNode fixed = TestNode.box(40, 5).shrink(0);
        TestNode second = TestNode.row(TestNode.box(100, 5), fixed);
        second.layout(120, 10);
        assertEquals(40, fixed.width, EPSILON);
        assertEquals(80, second.children.getFirst().width, EPSILON);

        row.layout(120, 10);
        assertEquals(48, small.width, EPSILON);
        assertEquals(72, large.width, EPSILON);
    }

    @Test
    void wrappingTextInAColumnMeasuresAtTheColumnWidth() {
        // 100 units of text in 9-unit lines, in a column 40 units wide: three lines.
        TestNode paragraph = TestNode.text(100, 9);
        TestNode column = TestNode.column(paragraph);
        column.properties.setPadding(Insets.all(5));
        column.layoutLoose(50, 500);
        assertEquals(40, paragraph.width, EPSILON);
        assertEquals(27, paragraph.height, EPSILON);
        assertEquals(37, column.height, EPSILON);
    }

    @Test
    void settingsRowPushesTheControlToTheRightEdge() {
        // The README example: a label and a toggle in a row inside a padded column.
        TestNode label = TestNode.box(60, 7);
        TestNode toggle = TestNode.box(20, 11).shrink(0);
        TestNode row = TestNode.row(label, toggle);
        row.flex.setJustify(Justify.SPACE_BETWEEN);
        TestNode title = TestNode.box(40, 12);
        TestNode column = TestNode.column(title, row);
        column.flex.setGap(12);
        column.properties.setPadding(Insets.all(24));
        // A container without a width hugs its content, where SPACE_BETWEEN has nothing to share. Give it one.
        column.properties.setWidth(Length.fixed(300));
        column.layoutLoose(400, 200);
        assertEquals(252, row.width, EPSILON);
        assertEquals(232, toggle.x, EPSILON);
        assertEquals(2, label.y, EPSILON);
        assertEquals(24 + 12 + 12, row.y, EPSILON);
    }

    @Test
    void wrappingBreaksLinesAndDistributesThem() {
        TestNode[] items = new TestNode[5];
        for (int i = 0; i < items.length; i++) items[i] = TestNode.box(30, 10);
        TestNode row = TestNode.row(items);
        row.flex.setWrap(true);
        row.flex.setGap(5);
        row.flex.setCrossGap(4);
        row.flex.setAlignItems(Align.START);
        row.layoutLoose(100, 100);
        // Three of width 30 with two gaps of 5 fill 100 exactly. The rest wrap.
        assertEquals(0, items[3].x, EPSILON);
        assertEquals(14, items[3].y, EPSILON);
        assertEquals(24, row.height, EPSILON);

        row.flex.setAlignContent(Justify.END);
        row.layout(100, 50);
        assertEquals(26, items[0].y, EPSILON);
        assertEquals(40, items[3].y, EPSILON);
    }

    @Test
    void baselineAlignmentLinesUpText() {
        TestNode big = TestNode.box(20, 20);
        big.baselineOffset = 16;
        TestNode small = TestNode.box(20, 8);
        small.baselineOffset = 6;
        TestNode row = TestNode.row(big, small);
        row.flex.setAlignItems(Align.BASELINE);
        row.layoutLoose(100, 100);
        assertEquals(big.y + 16, small.y + 6, EPSILON);
    }

    @Test
    void marginsSeparateChildrenAndAlignSelfOverridesTheContainer() {
        TestNode a = TestNode.box(10, 10).margin(0, 4, 0, 2);
        TestNode b = TestNode.box(10, 10);
        b.properties.setAlignSelf(Align.END);
        TestNode row = TestNode.row(a, b);
        row.layout(100, 30);
        assertEquals(2, a.x, EPSILON);
        assertEquals(16, b.x, EPSILON);
        assertEquals(20, b.y, EPSILON);
    }

    @Test
    void goneAndAbsoluteChildrenDoNotTakeSpace() {
        TestNode gone = TestNode.box(50, 10);
        gone.properties.setVisibility(Visibility.GONE);
        TestNode floating = TestNode.box(30, 10);
        floating.properties.setPosition(Position.ABSOLUTE);
        floating.properties.setAnchor(Anchor.BOTTOM_RIGHT);
        TestNode kept = TestNode.box(10, 10);
        TestNode row = TestNode.row(gone, floating, kept);
        row.layout(100, 40);
        assertEquals(0, kept.x, EPSILON);
        assertEquals(70, floating.x, EPSILON);
        assertEquals(30, floating.y, EPSILON);
    }

    @Test
    void textKeepsItsHeightInAShortColumnWhileOtherChildrenShrink() {
        TestNode text = TestNode.text(30, 10);
        TestNode box = TestNode.box(10, 10);
        TestNode column = TestNode.column(text, box);
        column.layout(10, 20);
        // Three lines of text stay 30 tall and overflow; the box gives up all of its height.
        assertEquals(30, text.height, EPSILON);
        assertEquals(0, box.height, EPSILON);
        assertEquals(30, box.y, EPSILON);
    }

    @Test
    void growingChildrenShrinkBeforeFixedOnes() {
        // Regression: with CSS shrinking, a header above a growing body lost height whenever the body overflowed.
        TestNode header = TestNode.box(10, 20);
        TestNode body = TestNode.box(10, 100).grow(1);
        TestNode.column(header, body).layout(10, 60);
        assertEquals(20, header.height, EPSILON);
        assertEquals(40, body.height, EPSILON);

        // Once the growing child reaches its minimum, the others shrink as usual.
        TestNode header2 = TestNode.box(10, 20);
        TestNode body2 = TestNode.box(10, 100).grow(1);
        body2.properties.setMinHeight(Length.fixed(50));
        TestNode.column(header2, body2).layout(10, 60);
        assertEquals(10, header2.height, EPSILON);
        assertEquals(50, body2.height, EPSILON);
    }
}
