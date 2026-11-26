package dev.wiktorfila.filamcui.demo;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.GpuQueryPool;
import java.util.Arrays;
import java.util.function.DoubleConsumer;

/** Delayed timestamp results. Never wait for an unavailable slot or overwrite it. */
final class GpuTimings implements AutoCloseable {
    private static final int SLOTS = 16;
    private final GpuQueryPool pool = RenderSystem.getDevice().createTimestampQueryPool(SLOTS * 2);
    private final double nanosPerTick = RenderSystem.getDevice().getDeviceInfo().timestampPeriod();
    private final int[] modes = new int[SLOTS];
    private int position;
    private int active = -1;

    GpuTimings() {
        Arrays.fill(modes, -1);
    }

    void begin(int mode, DoubleConsumer sample) {
        int slot = position;
        position = (position + 1) % SLOTS;
        if (modes[slot] >= 0) {
            var previousEnd = pool.getValue(slot * 2 + 1);
            if (previousEnd.isEmpty()) return;
            var previousStart = pool.getValue(slot * 2);
            if (modes[slot] == mode && previousStart.isPresent()) {
                long delta = previousEnd.getAsLong() - previousStart.getAsLong();
                if (delta >= 0) sample.accept(delta * nanosPerTick * 1e-6);
            }
        }
        active = slot;
        modes[slot] = mode;
        RenderSystem.getDevice().createCommandEncoder().writeTimestamp(pool, slot * 2);
    }

    void end() {
        if (active >= 0) {
            RenderSystem.getDevice().createCommandEncoder().writeTimestamp(pool, active * 2 + 1);
            active = -1;
        }
    }

    @Override
    public void close() {
        pool.close();
    }
}
