package dev.wiktorfila.filamcui.internal;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.TreeMap;

/** Horizontal pair adjustments from a TrueType format 0 kern table, in font units. */
final class KerningTable {
    static final KerningTable EMPTY = new KerningTable(new int[0], new short[0]);
    private static final int KERN_TAG = 0x6B65726E;
    private final int[] pairs;
    private final short[] values;

    private KerningTable(int[] pairs, short[] values) {
        this.pairs = pairs;
        this.values = values;
    }

    int get(int left, int right) {
        if (pairs.length == 0 || left > 0xFFFF || right > 0xFFFF) return 0;
        int index = Arrays.binarySearch(pairs, left << 16 | right);
        return index >= 0 ? values[index] : 0;
    }

    int size() {
        return pairs.length;
    }

    /** Reads horizontal, non-minimum, non-cross-stream format 0 subtables. Malformed data yields no kerning. */
    static KerningTable parse(ByteBuffer font) {
        ByteBuffer data = font.duplicate().order(ByteOrder.BIG_ENDIAN);
        try {
            int base = data.position();
            int tables = Short.toUnsignedInt(data.getShort(base + 4));
            int kern = -1;
            for (int i = 0; i < tables; i++) {
                int record = base + 12 + i * 16;
                if (data.getInt(record) == KERN_TAG) {
                    kern = base + data.getInt(record + 8);
                    break;
                }
            }
            if (kern < 0 || data.getShort(kern) != 0) return EMPTY;
            int count = Short.toUnsignedInt(data.getShort(kern + 2));
            var collected = new TreeMap<Integer, Integer>();
            int subtable = kern + 4;
            for (int i = 0; i < count; i++) {
                int length = Short.toUnsignedInt(data.getShort(subtable + 2));
                int coverage = Short.toUnsignedInt(data.getShort(subtable + 4));
                if (coverage >>> 8 == 0 && (coverage & 0x7) == 0x1) {
                    int pairCount = Short.toUnsignedInt(data.getShort(subtable + 6));
                    for (int p = 0; p < pairCount; p++) {
                        int entry = subtable + 14 + p * 6;
                        int key = Short.toUnsignedInt(data.getShort(entry)) << 16 | Short.toUnsignedInt(data.getShort(entry + 2));
                        collected.merge(key, (int) data.getShort(entry + 4), Integer::sum);
                    }
                    // The 16-bit length overflows for large tables. A lone subtable is sized by its pair count.
                    if (count == 1) length = 14 + pairCount * 6;
                }
                subtable += length;
            }
            int[] keys = new int[collected.size()];
            short[] adjustments = new short[keys.length];
            int i = 0;
            for (var entry : collected.entrySet()) {
                keys[i] = entry.getKey();
                adjustments[i++] = (short) Math.clamp(entry.getValue(), Short.MIN_VALUE, Short.MAX_VALUE);
            }
            return new KerningTable(keys, adjustments);
        } catch (IndexOutOfBoundsException malformed) {
            return EMPTY;
        }
    }
}
