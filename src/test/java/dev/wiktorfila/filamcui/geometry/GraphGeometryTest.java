package dev.wiktorfila.filamcui.geometry;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class GraphGeometryTest {
    @Test
    void filledAreaSplitsAtBaselineCrossings() {
        float[] area = GraphGeometry.area(new float[]{0, 0, 4, 6}, 3);
        assertArrayEquals(new float[]{0, 0, 0, 3, 2, 3, 2, 3, 2, 3, 2, 3, 4, 3, 4, 6}, area);
    }

    @Test
    void strokeBuildsOneSharedPairAtTheMiterAndDoesNotOwnInput() {
        float[] input = {0, 5, 5, 0, 10, 5};
        assertEquals(new Rect(0, 0, 10, 5), GraphGeometry.bounds(input));
        float[] strip = GraphGeometry.stroke(input, 2);
        assertEquals(new Rect(0, 0, 10, 5), GraphGeometry.bounds(input));
        assertEquals(12, strip.length);
        assertEquals(5, strip[4], 1e-6);
        assertEquals(5, strip[6], 1e-6);
        assertEquals(-2 * Math.sqrt(2), strip[5], 1e-6);
        assertEquals(2 * Math.sqrt(2), strip[7], 1e-6);
        float first = strip[0];
        input[0] = -500;
        assertEquals(first, strip[0]);
        assertThrows(IllegalArgumentException.class, () -> GraphGeometry.bounds(new float[]{0, 0, 0, 1}));
    }

    @Test
    void verticalAndReversingPathsHaveFiniteBoundsAndVertices() {
        float[] path = {10, 0, 10, 10, 10, 0, 0, 5};
        assertEquals(new Rect(0, 0, 10, 10), GraphGeometry.strokeBounds(path));
        for (float coordinate : GraphGeometry.stroke(path, 2)) assertTrue(Float.isFinite(coordinate));
        assertThrows(IllegalArgumentException.class, () -> GraphGeometry.strokeBounds(new float[]{0, 0, 0, 0}));
    }

    @Test
    void clippingUsesHalfOpenRectangles() {
        Rect outer = new Rect(1, 1, 8, 8);
        assertEquals(new Rect(5, 1, 4, 3), outer.intersect(new Rect(5, 0, 10, 4)));
        assertTrue(outer.intersect(new Rect(9, 1, 1, 1)).empty());
    }
}
