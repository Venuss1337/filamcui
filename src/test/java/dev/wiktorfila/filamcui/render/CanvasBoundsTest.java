package dev.wiktorfila.filamcui.render;

import static org.junit.jupiter.api.Assertions.*;

import dev.wiktorfila.filamcui.geometry.Rect;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.joml.Matrix3x2f;
import org.junit.jupiter.api.Test;

class CanvasBoundsTest {
    @Test
    void fractionalEdgesRoundOutAndNestedClipsCanDisappear() {
        var transformed = Canvas.screenBounds(new Rect(0, 0, 10.3f, 6), new Matrix3x2f().translate(2.8f, 3.7f).scale(2, 1));
        assertEquals(new ScreenRectangle(2, 3, 22, 7), transformed);
        var first = transformed.intersection(new ScreenRectangle(4, 5, 8, 12));
        assertEquals(new ScreenRectangle(4, 5, 8, 5), first);
        assertNull(first.intersection(new ScreenRectangle(12, 5, 8, 5)));
    }
}
