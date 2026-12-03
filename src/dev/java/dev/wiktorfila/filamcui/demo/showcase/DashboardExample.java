package dev.wiktorfila.filamcui.demo.showcase;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.ButtonVariant;
import dev.wiktorfila.filamcui.components.Flex;
import dev.wiktorfila.filamcui.components.PageSwitcher;
import dev.wiktorfila.filamcui.components.SampleBuffer;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Anchor;
import dev.wiktorfila.filamcui.layout.Track;
import dev.wiktorfila.filamcui.render.Canvas;
import dev.wiktorfila.filamcui.screen.UiScreen;
import dev.wiktorfila.filamcui.state.State;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Tone;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icons;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Example: a data-rich monitor in FilaScope's manner, with live frame times from this game: an average frame
 * rate, lows, a distribution, a frame-time strip that keeps every spike, and grouped readings.
 */
public final class DashboardExample extends UiScreen {
    private static final int FRAMES = 300;
    private static final String[] BUCKETS = {"Under 8.3 ms", "8.3 – 16.7 ms", "16.7 – 33.3 ms", "33.3 ms or more"};
    private static final float[] LIMITS = {8.333f, 16.667f, 33.333f};

    enum Tab { LIVE, HISTORY, NOTES }

    private final SampleBuffer frames = new SampleBuffer(FRAMES);
    private final float[] sorted = new float[FRAMES];
    private final int[] buckets = new int[4];
    private final State<Tab> tab = State.of(Tab.LIVE);
    private float averageMs;
    private float onePercentLow;
    private float p99;
    private float longest;
    private int count;

    public DashboardExample(Screen parent) {
        super(Component.literal("Frame monitor example"), parent);
        setPausesGame(false);
    }

    /** Recomputes statistics from the frame buffer. Sorting 300 values each frame is a few microseconds. */
    private void sample(long frameNanos) {
        frames.add(frameNanos / 1e6f);
        count = frames.size();
        float total = 0;
        Arrays.fill(buckets, 0);
        for (int i = 0; i < count; i++) {
            float ms = frames.value(i);
            sorted[i] = ms;
            total += ms;
            int bucket = 0;
            while (bucket < LIMITS.length && ms >= LIMITS[bucket]) bucket++;
            buckets[bucket]++;
        }
        Arrays.sort(sorted, 0, count);
        averageMs = count == 0 ? 0 : total / count;
        longest = count == 0 ? 0 : sorted[count - 1];
        p99 = count == 0 ? 0 : sorted[Math.min(count - 1, (int) Math.floor(count * 0.99))];
        // The 1% low is the frame rate of the slowest 1% of frames: the inverse of their mean duration.
        int slowest = Math.max(1, count / 100);
        float slowTotal = 0;
        for (int i = count - slowest; i < count; i++) slowTotal += sorted[Math.max(0, i)];
        onePercentLow = count == 0 ? 0 : 1000f / (slowTotal / slowest);
    }

    @Override
    protected Element<?> build() {
        var header = row(
            icon(Icons.CHART).iconSize(9),
            title("Frame monitor"),
            badge("Live data from this game").tone(Tone.ACCENT).margin(0, 0, 0, 4),
            spacer(),
            tabs(List.of(Tab.values()), value -> switch (value) {
                case LIVE -> "Live";
                case HISTORY -> "History";
                case NOTES -> "Notes";
            }).bind(tab),
            spacer(),
            iconButton(Icons.CLOSE).variant(ButtonVariant.GHOST).tooltip("Close", "Esc").onClick(this::close)
        ).gap(7).align(Align.CENTER);

        var pages = new PageSwitcher<>(List.of(Tab.values()), tab, this::page).grow(1);
        return panel(header, separator(), pages)
            .watch(() -> Minecraft.getInstance().getFrameTimeNs(), this::sample)
            .gap(10).padding(14, 16, 16, 16)
            .widthPercent(94).maxWidth(640).heightPercent(92).maxHeight(380)
            .anchor(Anchor.CENTER);
    }

    private Element<?> page(Tab value) {
        return switch (value) {
            case LIVE -> livePage();
            case HISTORY -> emptyState(Icons.CLOCK, "No recordings yet", "Recordings of earlier sessions would appear here.")
                .action(button("Start recording").variant(ButtonVariant.TINTED).leadingIcon(Icons.RECORD)).grow(1);
            case NOTES -> column(heading("About this example"),
                text("The numbers are measured from this game's own frames each time a frame is drawn. The strip shows "
                    + "every frame of the last few seconds: a frame is never averaged away, so stutters stay visible. "
                    + "Readings are raw; only the large numbers glide.").secondary().maxWidth(420)).gap(6);
        };
    }

    private Element<?> livePage() {
        var hero = column(
            label("AVERAGE FPS"),
            text(() -> count == 0 ? "–" : String.valueOf(Math.round(1000f / Math.max(averageMs, 0.001f)))).role(TextRole.DISPLAY),
            text(() -> String.format(Locale.ROOT, "Last %d frames", count)).role(TextRole.CAPTION).tertiary().margin(0, 0, 8, 0),
            row(figure("1% LOW", () -> count < 100 ? "–" : String.valueOf(Math.round(onePercentLow))),
                figure("P99", () -> String.format(Locale.ROOT, "%.1f ms", p99))).gap(18),
            label("DISTRIBUTION").margin(10, 0, 2, 0),
            distribution()
        ).gap(3).width(158);

        var chart = column(
            row(label("FRAME TIME"), spacer(),
                text(() -> buckets[3] + " over 33 ms").role(TextRole.CAPTION).tertiary()).gap(6).align(Align.CENTER),
            // A fixed scale: one hitch of hundreds of milliseconds would otherwise flatten every other frame.
            // Longer frames are clipped at the top in red; the readings below give their exact length.
            barChart(frames).unit("ms").max(50).gap(0)
                .colors(ms -> ms >= 33.3f ? 0xFFF0604F : ms >= 16.7f ? 0xFFF5B23D : 0xD96DA7EC)
                .minHeight(90).grow(1),
            row(caption("older"), spacer(), caption("now")).gap(4)
        ).gap(5).grow(1);

        var readings = grid(
            readingColumn("FRAME TIME", keyValues()
                .row("Latest", () -> String.format(Locale.ROOT, "%.2f ms", frames.latest()))
                .row("Average", () -> String.format(Locale.ROOT, "%.2f ms", averageMs))
                .row("Longest", () -> String.format(Locale.ROOT, "%.1f ms", longest))),
            readingColumn("MEMORY", column(keyValues()
                .row("Used", () -> usedMemory() + " MiB")
                .row("Limit", () -> Runtime.getRuntime().maxMemory() / (1024 * 1024) + " MiB"),
                progress(() -> (float) usedMemory() / Math.max(1, Runtime.getRuntime().maxMemory() / (1024 * 1024))).margin(3, 0, 0, 0)).gap(4)),
            readingColumn("WINDOW", keyValues()
                .row("Size", () -> Minecraft.getInstance().getWindow().getWidth() + " × " + Minecraft.getInstance().getWindow().getHeight())
                .row("GUI scale", () -> String.valueOf(Minecraft.getInstance().getWindow().getGuiScale()))),
            readingColumn("WORLD", keyValues()
                .row("Entities", () -> Minecraft.getInstance().level == null ? "–" : String.valueOf(Minecraft.getInstance().level.getEntityCount()))
                .row("Paused", () -> Minecraft.getInstance().isPaused() ? "Yes" : "No"))
        ).columns(Track.flex(1), Track.flex(1), Track.flex(1), Track.flex(1)).gap(16);

        // In a short window the page scrolls; otherwise the chart grows to fill the height.
        return scroll(column(row(hero, chart).gap(16).align(Align.STRETCH).grow(1), separator(), readings).gap(10)).grow(1);
    }

    private Flex distribution() {
        Flex rows = column().gap(4);
        for (int i = 0; i < BUCKETS.length; i++) {
            int index = i;
            Tone tone = i == 3 ? Tone.DANGER : i == 2 ? Tone.WARNING : Tone.ACCENT;
            rows.add(row(
                caption(BUCKETS[i]).width(64),
                progress(() -> count == 0 ? 0f : (float) buckets[index] / count).tone(tone).grow(1),
                text(() -> count == 0 ? "0%" : Math.round(100f * buckets[index] / count) + "%").role(TextRole.CAPTION_STRONG).width(26)
                    .align(Canvas.Align.RIGHT)
            ).gap(6).align(Align.CENTER));
        }
        return rows;
    }

    private static Element<?> figure(String name, Supplier<String> value) {
        return column(label(name), text(value).role(TextRole.HEADLINE)).gap(2);
    }

    private static Element<?> readingColumn(String name, Element<?> content) {
        return column(label(name), content).gap(6);
    }

    private static long usedMemory() {
        Runtime runtime = Runtime.getRuntime();
        return (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
    }
}
