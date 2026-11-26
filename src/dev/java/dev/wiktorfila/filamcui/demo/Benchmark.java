package dev.wiktorfila.filamcui.demo;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sun.management.ThreadMXBean;
import dev.wiktorfila.filamcui.internal.Backdrop;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Development-only repeatable panorama workloads. Readback is outside the measurement windows. */
public final class Benchmark {
    static final boolean ENABLED = Boolean.getBoolean("filamcui.benchmark");
    private static final Logger LOG = LoggerFactory.getLogger("FilaMCUI benchmark");
    private static final Path OUTPUT = Path.of("filamcui-benchmark");
    private static final long WARMUP = 3_000_000_000L;
    private static final long DURATION = 5_000_000_000L;
    private static final String[] MODES = {"baseline", "hud", "demo", "stress"};
    private static final ThreadMXBean THREAD = ManagementFactory.getPlatformMXBean(ThreadMXBean.class);
    private static final double[][] SAMPLES = ENABLED ? new double[6][24_000] : null;
    private static final double[] GPU = ENABLED ? new double[24_000] : null;
    private static final ArrayList<WeakReference<DemoScreen>> RETIRED = new ArrayList<>();
    private static GpuTimings gpu;
    private static int gpuCount;
    private static double cpuSum;
    private static int initialWidth;
    private static int initialHeight;
    private static final StringBuilder REPORT = new StringBuilder();
    private static long phaseStart;
    private static long lastFrame;
    private static long beginWall;
    private static long beginCpu;
    private static long beginBytes;
    private static long extraction;
    private static long extractionStart;
    private static long extractionBytes;
    private static long extractionStartBytes;
    private static long captureStart;
    private static long allocationStart;
    private static int count;
    private static int mode;
    private static int lifecycle;
    private static long nextCycle;
    private static boolean measuring;
    private static boolean started;
    private static boolean finished;
    private static Screen previousScreen;

    private Benchmark() {}

    static boolean started() { return started; }
    static int mode() { return mode; }

    static void start() {
        started = true;
        Minecraft client = Minecraft.getInstance();
        previousScreen = client.gui.screen();
        client.options.enableVsync().set(false);
        client.options.framerateLimit().set(260);
        client.options.guiScale().set(2);
        phaseStart = System.nanoTime();
        initialWidth = client.getWindow().getScreenWidth();
        initialHeight = client.getWindow().getScreenHeight();
        try {
            gpu = new GpuTimings();
        } catch (UnsupportedOperationException unsupported) {
            LOG.info("GPU timestamps unavailable on this backend");
        }
        var device = RenderSystem.getDevice().getDeviceInfo();
        line("device=%s, backend=%s, driver=%s, Java=%s", device.name(), device.backendName(),
            device.driverInfo(), System.getProperty("java.version"));
        line("target=%dx%d, GUI scale=%d, cap=260, vsync=false, warmup=3s, sample=5s",
            client.getWindow().getWidth(), client.getWindow().getHeight(), client.getWindow().getGuiScale());
    }

    static void beginExtraction() {
        if (!started || finished || mode >= MODES.length) return;
        long now = System.nanoTime();
        if (now - phaseStart < WARMUP) return;
        extractionStart = now;
        extractionStartBytes = THREAD != null ? THREAD.getCurrentThreadAllocatedBytes() : -1;
    }

    static void endExtraction() {
        if (extractionStart == 0) return;
        extraction = System.nanoTime() - extractionStart;
        extractionBytes = extractionStartBytes >= 0 ? THREAD.getCurrentThreadAllocatedBytes() - extractionStartBytes : -1;
        extractionStart = 0;
    }

    public static void beginGui() {
        if (measuring && gpu != null) gpu.begin(mode, Benchmark::gpuSample);
    }

    public static void endGui() {
        if (measuring && gpu != null) gpu.end();
    }

    private static void gpuSample(double millis) {
        if (gpuCount < GPU.length) GPU[gpuCount++] = millis;
    }

    static void closeGpu() {
        if (gpu != null) {
            gpu.close();
            gpu = null;
        }
    }

    public static void beginRender() {
        if (!started || finished || mode >= MODES.length) return;
        long now = System.nanoTime();
        measuring = now - phaseStart >= WARMUP;
        if (measuring) {
            beginWall = now;
            beginCpu = THREAD != null ? THREAD.getCurrentThreadCpuTime() : -1;
            beginBytes = THREAD != null ? THREAD.getCurrentThreadAllocatedBytes() : -1;
        }
    }

    public static void endRender() {
        if (!started || finished) return;
        long now = System.nanoTime();
        if (mode >= MODES.length) {
            lifecycle(now);
            return;
        }
        if (measuring && count < SAMPLES[0].length && lastFrame != 0) {
            long cpu = beginCpu >= 0 ? THREAD.getCurrentThreadCpuTime() - beginCpu : -1;
            long bytes = beginBytes >= 0 ? THREAD.getCurrentThreadAllocatedBytes() - beginBytes : -1;
            SAMPLES[0][count] = (now - lastFrame) * 1e-6;
            SAMPLES[1][count] = (now - beginWall) * 1e-6;
            SAMPLES[2][count] = cpu * 1e-6;
            cpuSum += cpu * 1e-6;
            SAMPLES[3][count] = bytes;
            SAMPLES[4][count] = extraction * 1e-6;
            SAMPLES[5][count] = extractionBytes;
            count++;
        }
        lastFrame = now;
        extraction = 0;
        extractionBytes = 0;
        if (now - phaseStart < WARMUP + DURATION || count == 0) return;

        line("%s n=%d, frame interval ms=%s, render wall ms=%s, render CPU ms=%s, render bytes=%s, FilaMCUI extraction ms=%s, extraction bytes=%s",
            MODES[mode], count, summary(0), summary(1), summary(2), summary(3), summary(4), summary(5));
        line("  render CPU mean=%.3f ms, GUI GPU=%s ms (n=%d)", cpuSum / count,
            gpuCount == 0 ? "unavailable" : summary(GPU, gpuCount), gpuCount);
        gpuCount = 0;
        cpuSum = 0;
        line("  framebuffers=%d, estimated bytes=%d, captures=%d, allocations=%d",
            Backdrop.estimatedBytes() > 0 ? 2 : 0, Backdrop.estimatedBytes(),
            Backdrop.captures() - captureStart, Backdrop.allocations() - allocationStart);
        if (mode == 1 || mode == 2) screenshot(MODES[mode]);
        captureStart = Backdrop.captures();
        allocationStart = Backdrop.allocations();
        count = 0;
        lastFrame = 0;
        phaseStart = System.nanoTime();
        mode++;
        measuring = false;
    }

    private static void lifecycle(long now) {
        if (now < nextCycle) return;
        nextCycle = now + 150_000_000L;
        Minecraft client = Minecraft.getInstance();
        var window = client.getWindow();
        if (lifecycle < 24) {
            boolean opening = lifecycle++ % 2 == 0;
            if (opening) {
                if (lifecycle > 1) line("closed %d: bytes=%d", lifecycle / 2, Backdrop.estimatedBytes());
            } else if (client.gui.screen() instanceof DemoScreen demo) {
                line("open %d: bytes=%d, active animations=%d", lifecycle / 2, Backdrop.estimatedBytes(), demo.activeAnimations());
                RETIRED.add(new WeakReference<>(demo));
            }
            client.schedule(() -> client.gui.setScreen(opening ? new DemoScreen(previousScreen, () -> 2) : previousScreen));
            return;
        }
        switch (lifecycle++) {
            case 24 -> {
                line("closed 12: bytes=%d", Backdrop.estimatedBytes());
                client.schedule(() -> {
                    client.gui.setScreen(new DemoScreen(previousScreen, () -> 2));
                    window.setWindowed(1280, 720);
                });
            }
            case 25 -> {
                line("resized target=%dx%d, bytes=%d", window.getWidth(), window.getHeight(), Backdrop.estimatedBytes());
                screenshot("resized");
                client.schedule(() -> window.setFullscreen(true));
                nextCycle = now + 650_000_000L;
            }
            case 26 -> {
                line("fullscreen target=%dx%d, bytes=%d", window.getWidth(), window.getHeight(), Backdrop.estimatedBytes());
                client.schedule(() -> {
                    window.setWindowed(initialWidth, initialHeight);
                    client.options.guiScale().set(1);
                });
                nextCycle = now + 650_000_000L;
            }
            case 27 -> {
                line("restored target=%dx%d, scale=%d, bytes=%d", window.getWidth(), window.getHeight(),
                    window.getGuiScale(), Backdrop.estimatedBytes());
                if (client.gui.screen() instanceof DemoScreen demo) RETIRED.add(new WeakReference<>(demo));
                nextCycle = Long.MAX_VALUE;
                client.schedule(() -> client.reloadResourcePacks().whenComplete((ignored, error) -> {
                    line("resource reload success=%s, live bytes at completion=%d", error == null, Backdrop.estimatedBytes());
                    nextCycle = System.nanoTime() + 2_200_000_000L;
                }));
            }
            case 28 -> {
                line("visible after reload: bytes=%d", Backdrop.estimatedBytes());
                client.schedule(() -> client.gui.setScreen(previousScreen));
            }
            default -> {
                line("closed after reload: bytes=%d", Backdrop.estimatedBytes());
                System.gc();
                line("retired demo screens reachable after GC request=%d/%d",
                    RETIRED.stream().filter(ref -> ref.get() != null).count(), RETIRED.size());
                closeGpu();
                finished = true;
                try {
                    Files.createDirectories(OUTPUT);
                    Files.writeString(OUTPUT.resolve("results.txt"), REPORT);
                } catch (IOException failure) {
                    LOG.error("Cannot write report", failure);
                }
                client.stop();
            }
        }
    }

    private static void screenshot(String name) {
        Screenshot.takeScreenshot(Minecraft.getInstance().gameRenderer.mainRenderTarget(), image -> {
            try (image) {
                Files.createDirectories(OUTPUT);
                image.writeToFile(OUTPUT.resolve(name + ".png"));
            } catch (IOException failure) {
                LOG.error("Cannot write screenshot", failure);
            }
        });
    }

    private static String summary(int index) {
        return summary(SAMPLES[index], count);
    }

    private static String summary(double[] values, int count) {
        Arrays.sort(values, 0, count);
        return String.format(Locale.ROOT, "%.3f / %.3f / %.3f",
            values[(count - 1) / 2], values[(int) ((count - 1) * 0.95)], values[(int) ((count - 1) * 0.99)]);
    }

    private static void line(String format, Object... arguments) {
        String line = String.format(Locale.ROOT, format, arguments);
        LOG.info(line);
        REPORT.append(line).append('\n');
    }
}
