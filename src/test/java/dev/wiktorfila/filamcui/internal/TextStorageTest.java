package dev.wiktorfila.filamcui.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.util.HashSet;
import org.junit.jupiter.api.Test;

final class TextStorageTest {
    private static ByteBuffer font(int coverage, int[][] pairs) {
        int kernOffset = 12 + 16;
        int subtableLength = 14 + pairs.length * 6;
        ByteBuffer data = ByteBuffer.allocate(kernOffset + 4 + subtableLength);
        data.putInt(0x00010000).putShort((short) 1).putShort((short) 16).putShort((short) 0).putShort((short) 0);
        data.putInt(0x6B65726E).putInt(0).putInt(kernOffset).putInt(4 + subtableLength);
        data.putShort((short) 0).putShort((short) 1);
        data.putShort((short) 0).putShort((short) subtableLength).putShort((short) coverage);
        data.putShort((short) pairs.length).putShort((short) 0).putShort((short) 0).putShort((short) 0);
        for (int[] pair : pairs) data.putShort((short) pair[0]).putShort((short) pair[1]).putShort((short) pair[2]);
        return data.flip();
    }

    @Test
    void readsHorizontalPairs() {
        var table = KerningTable.parse(font(1, new int[][]{{4, 9, -120}, {4, 12, 35}, {700, 3, -7}}));
        assertEquals(3, table.size());
        assertEquals(-120, table.get(4, 9));
        assertEquals(35, table.get(4, 12));
        assertEquals(-7, table.get(700, 3));
        assertEquals(0, table.get(9, 4));
    }

    @Test
    void ignoresCrossStreamAndMalformedTables() {
        assertEquals(0, KerningTable.parse(font(1 | 4, new int[][]{{1, 2, 3}})).size());
        assertEquals(0, KerningTable.parse(ByteBuffer.allocate(10)).size());
        var truncated = font(1, new int[][]{{1, 2, 3}, {1, 3, 4}});
        assertEquals(0, KerningTable.parse(truncated.limit(truncated.limit() - 4)).size());
    }

    @Test
    void packsWithoutOverlapAndReportsOverflow() {
        var packer = new ShelfPacker(64, 2);
        var occupied = new HashSet<Long>();
        int inserted = 0;
        ShelfPacker.Slot slot;
        while ((slot = packer.insert(10, 12)) != null) {
            for (int y = 0; y < 12; y++) {
                for (int x = 0; x < 10; x++) {
                    long cell = (long) slot.page() << 40 | (long) (slot.y() + y) << 20 | (slot.x() + x);
                    assertTrue(occupied.add(cell), "Overlapping glyph cells");
                    assertTrue(slot.x() + x < 64 && slot.y() + y < 64);
                }
            }
            inserted++;
        }
        assertEquals(2 * 6 * 5, inserted);
        assertEquals(2, packer.pages());
        assertNull(packer.insert(65, 1));
        packer.clear();
        assertNotNull(packer.insert(64, 64));
    }
}
