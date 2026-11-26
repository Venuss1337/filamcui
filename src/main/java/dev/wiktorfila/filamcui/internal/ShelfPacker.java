package dev.wiktorfila.filamcui.internal;

import java.util.ArrayList;

/** Packs rectangles into rows of fixed-size square pages. Space is reclaimed only by clearing. */
final class ShelfPacker {
    record Slot(int page, int x, int y) {}

    private final int size;
    private final int maxPages;
    private final ArrayList<int[]> shelves = new ArrayList<>(); // page, y, height, next x
    private int pages;
    private int pageTop;

    ShelfPacker(int size, int maxPages) {
        this.size = size;
        this.maxPages = maxPages;
    }

    /** Null when the rectangle does not fit in the remaining pages. */
    Slot insert(int width, int height) {
        if (width <= 0 || height <= 0 || width > size || height > size) return null;
        int[] best = null;
        for (int[] shelf : shelves) {
            // Reuse a shelf when the glyph fits without wasting more than a third of its height.
            if (shelf[2] >= height && shelf[2] * 2 <= height * 3 && size - shelf[3] >= width
                && (best == null || shelf[2] < best[2])) {
                best = shelf;
            }
        }
        if (best == null) {
            if (pages == 0 || pageTop + height > size) {
                if (pages == maxPages) return null;
                pages++;
                pageTop = 0;
            }
            best = new int[]{pages - 1, pageTop, height, 0};
            pageTop += height;
            shelves.add(best);
        }
        Slot slot = new Slot(best[0], best[3], best[1]);
        best[3] += width;
        return slot;
    }

    int pages() {
        return pages;
    }

    void clear() {
        shelves.clear();
        pages = 0;
        pageTop = 0;
    }
}
