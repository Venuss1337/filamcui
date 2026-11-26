package dev.wiktorfila.filamcui.internal;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SizedResourceTest {
    @Test
    void repeatedResizeAndCloseKeepOneSlotAndReleaseEveryResource() {
        var owner = new SizedResource<Tracked>();
        int[] alive = {0};
        for (int i = 0; i < 1_000; i++) {
            int width = 100 + i % 7;
            Tracked current = owner.get(width, 88, (w, h) -> new Tracked(alive));
            assertSame(current, owner.get(width, 88, (w, h) -> fail("Unexpected reallocation")));
            assertEquals(1, alive[0]);
        }
        owner.close();
        owner.close();
        assertEquals(0, alive[0]);
        assertEquals(0, owner.pixels());
    }

    @Test
    void allocationFailurePreservesTheCurrentSizeAndResource() {
        try (var owner = new SizedResource<Tracked>()) {
            Tracked stable = owner.get(1, 2, (w, h) -> new Tracked(new int[]{0}));
            assertThrows(IllegalStateException.class,
                () -> owner.get(3, 4, (w, h) -> { throw new IllegalStateException("Creation failed"); }));
            assertEquals(2, owner.pixels());
            assertSame(stable, owner.get(1, 2, (w, h) -> fail("Replacement lost stable resource")));
            assertEquals(1, stable.alive[0]);
        }
    }

    private record Tracked(int[] alive) implements AutoCloseable {
        private Tracked { alive[0]++; }
        @Override public void close() { assertTrue(alive[0]-- > 0); }
    }
}
