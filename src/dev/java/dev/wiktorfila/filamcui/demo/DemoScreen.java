package dev.wiktorfila.filamcui.demo;

import com.mojang.blaze3d.platform.InputConstants;
import dev.wiktorfila.filamcui.animation.MotionClock;
import dev.wiktorfila.filamcui.animation.Spring;
import dev.wiktorfila.filamcui.geometry.Corners;
import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.render.Canvas;
import dev.wiktorfila.filamcui.render.Material;
import dev.wiktorfila.filamcui.text.TextStyle;
import dev.wiktorfila.filamcui.text.Typeface;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;

final class DemoScreen extends Screen {
    private static final Material GLASS = new Material(new Material.Gradient(0xC2284562, 0xE0141D34, 110),
        1, 0.93f, 0.24f, new Material.Border(0.6f, 0x76BDE7FF), new Material.Shadow(17, 0, 8, 0x71020616), 0.85f);
    // A development copy of an OFL font exercises the TrueType path without shipping it in the library.
    private static final TextStyle TYPE = new Typeface(Identifier.fromNamespaceAndPath("filamcui_demo", "font/inter.ttf")).at(6.5f);
    private static final TextStyle TYPE_LABEL = TYPE.withSize(4.75f).withTracking(0.1f);
    private static final Material CLEAR = new Material(new Material.Gradient(0xD52F4E64, 0xB61D344B, 125),
        1, 0, 0.15f, new Material.Border(0.55f, 0x59ACDFFF), Material.Shadow.NONE);
    private static final Material AMBER = new Material(new Material.Gradient(0xFF52352D, 0xFF272030, 100),
        1, 0, 0.17f, new Material.Border(0.55f, 0x7FFFBB91), Material.Shadow.NONE);
    private static final Component TITLE = Component.literal("Motion study");
    private static final Component HEADER = Component.literal("SYNTHETIC FRAME SIGNAL");
    private static final Component HUD_HEADER = Component.literal("FRAME SIGNAL");
    private static final Component LIVE = Component.literal("LIVE");
    private static final Component AMBER_LABEL = Component.literal("Amber / opaque");
    private static final Component PLUS = Component.literal("+");
    private static final Component MINUS = Component.literal("−");
    private static final Component DETAIL = Component.literal("Signal details");
    private static final Component CAPTION = Component.literal("Presentation uses a damped spring");
    private static final Component KEYS = Component.literal("Click details to toggle  /  R reduces motion  /  Esc closes");
    private static final Component LAB = Component.literal("LAB").withStyle(
        style -> style.withFont(new FontDescription.Resource(Identifier.withDefaultNamespace("uniform"))));
    private static final Identifier ICON = Identifier.withDefaultNamespace("textures/item/amethyst_shard.png");
    private static final Component MS = Component.literal("ms");
    private static final Corners ROUNDED = Corners.uniform(12);
    private static final int WHITE = 0xFFF1FAFF;
    private static final int MUTED = 0xFFC0D9ED;
    private static final int AQUA = 0xFF91F1E3;

    private final Screen parent;
    private final IntSupplier mode;
    private final MotionClock clock = new MotionClock();
    private final Spring number = new Spring(7.2, 3.2, 0.85, 0);
    private final Spring expand = new Spring(0, 2.8, 0.73, 0);
    private final Spring hover = new Spring(0, 4, 1, 0);
    private final float[] graph = new float[160];
    private long lastSignal = -1;
    private boolean expanded;
    private boolean animateEntrance = true;
    private boolean reduced;
    private boolean pointerInside;

    DemoScreen(Screen parent, IntSupplier mode) {
        super(TITLE);
        this.parent = parent;
        this.mode = mode;
    }

    int activeAnimations() {
        return (number.active() ? 1 : 0) + (expand.active() ? 1 : 0) + (hover.active() ? 1 : 0);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (minecraft.level == null) extractPanorama(graphics, delta);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int workload = mode.getAsInt();
        if (workload == 0) return;

        if (Benchmark.ENABLED) Benchmark.beginExtraction();
        try {
            var canvas = new Canvas(graphics);
            double now = clock.tick(System.nanoTime(), Benchmark.ENABLED || minecraft.isWindowActive());
            if (animateEntrance && Benchmark.ENABLED && workload == 2) {
                animateEntrance = false;
                expand.target(1, now, false);
                expanded = true;
            }
            long tick = (long) (now * 3);
            if (tick != lastSignal) {
                lastSignal = tick;
                number.target(6.4 + 1.4 * Math.sin(tick * 0.75) + 0.8 * Math.cos(tick * 1.37), now, reduced);
                if (Benchmark.ENABLED) {
                    expanded = (tick & 7) < 4;
                    expand.target(expanded ? 1 : 0, now, false);
                }
            }
            double value = number.advance(now, reduced);
            if (workload == 1) {
                hud(canvas, value, now);
                return;
            }

            float scale = Math.min(1.65f, Math.min((width - 16) / 352f, (height - 16) / 236f));
            if (scale <= 0) return;
            float left = (width - 352 * scale) / 2;
            float top = (height - 222 * scale) / 2;
            float panelX = (mouseX - left) / scale;
            float panelY = (mouseY - top) / scale;
            boolean inside = panelX >= 24 && panelX < 216 && panelY >= 151 && panelY < 171;
            if (pointerInside != inside) {
                pointerInside = inside;
                hover.target(inside ? 1 : 0, now, reduced);
            }
            expand.target(expanded ? 1 : 0, now, reduced);
            float open = (float) Math.clamp(expand.advance(now, reduced), 0, 1);
            float hot = (float) Math.clamp(hover.advance(now, reduced), 0, 1);
            try (var transform = canvas.transform(left, top, scale, scale, 1)) {
                dashboard(canvas, value, now, open, hot);
            }
            if (workload == 3) stress(canvas, now);
        } finally {
            if (Benchmark.ENABLED) Benchmark.endExtraction();
        }
    }

    private void hud(Canvas canvas, double value, double now) {
        canvas.surface(new Rect(12, 12, 116, 42), Corners.uniform(8), CLEAR);
        canvas.text(font, HUD_HEADER, 20, 18, MUTED, Canvas.Align.LEFT);
        canvas.text(font, metric(value), 20, 36, WHITE, Canvas.Align.LEFT);
        signal(now, 72, 41, 46, 10);
        canvas.polyline(graph, 0.85f, AQUA);
    }

    private void dashboard(Canvas canvas, double value, double now, float open, float hot) {
        canvas.surface(new Rect(0, 0, 352, 199 + open * 12), Corners.uniform(17), GLASS);
        canvas.line(24, 59, 328, 59, 0.45f, 0x75B1D5F4);
        canvas.surface(new Rect(24, 68, 304, 76), ROUNDED, CLEAR);
        for (int i = 0; i < 4; i++) {
            float y = 85 + i * 13;
            canvas.line(111, y, 314, y, 0.35f, 0x50BCE3FA);
        }
        try (var chart = canvas.clip(new Rect(110, 78, 204, 55))) {
            signal(now, 111, 118, 203, 30);
            canvas.area(graph, 132, 0x3A7BF6DB);
            canvas.polyline(graph, 1.2f, AQUA);
        }
        canvas.surface(new Rect(24, 151, 192, 20 + 25 * open), Corners.uniform(7), Material.solid(0x36122036));
        canvas.surface(new Rect(233, 151, 95, 31), Corners.uniform(8), AMBER);
        // The second frosted surface overlaps the first and borrows the same capture.
        canvas.surface(new Rect(277, -11, 50, 20), new Corners(8, 8, 3, 8), GLASS);

        canvas.layer();
        canvas.text(font, HEADER, 24, 19, MUTED, Canvas.Align.LEFT);
        try (var title = canvas.transform(24, 33, 1.9f, 1.9f, 1)) {
            canvas.text(font, TITLE, 0, 0, WHITE, Canvas.Align.LEFT);
        }
        canvas.text(font, LIVE, 327, 19, AQUA, Canvas.Align.RIGHT);
        try (var digits = canvas.transform(37, 81, 2.5f, 2.5f, 1)) {
            canvas.text(font, metric(value), 0, 0, WHITE, Canvas.Align.LEFT);
        }
        canvas.text(font, MS, 39, 114, MUTED, Canvas.Align.LEFT);
        canvas.text(font, DETAIL, 34, 157, WHITE, Canvas.Align.LEFT);
        canvas.text(font, expanded ? MINUS : PLUS, 205, 157, hot > 0.5f ? WHITE : AQUA, Canvas.Align.RIGHT);
        if (open > 0.02f) {
            try (var clip = canvas.clip(new Rect(25, 172, 190, 24 * open));
                 var fade = canvas.transform(0, 0, 1, 1, open)) {
                canvas.text(font, CAPTION, 34, 180, MUTED, Canvas.Align.LEFT);
            }
        }
        canvas.text(font, AMBER_LABEL, 280, 162, 0xFFFFE0C8, Canvas.Align.CENTER);
        canvas.text(font, KEYS, 176, 216, WHITE, Canvas.Align.CENTER);
        canvas.text(TYPE_LABEL, "TRUETYPE", 327, 41, MUTED, Canvas.Align.RIGHT);
        canvas.text(TYPE, "Kerned AVATAR · tabular " + metric(value).getString() + " ms", 327, 51, WHITE, Canvas.Align.RIGHT);
        canvas.image(ICON, new Rect(282, -7, 13, 13), 0xFFE2CAF9);
        canvas.text(font, LAB, 310, -5, WHITE, Canvas.Align.CENTER);
    }

    private void stress(Canvas canvas, double now) {
        for (int i = 0; i < 72; i++) {
            float x = 5 + i % 9 * Math.max(1, width - 60) / 9f;
            float y = 4 + i / 9 * Math.max(1, height - 30) / 8f;
            float wobble = (float) Math.sin(now * 3 + i) * 4;
            canvas.surface(new Rect(x, y + wobble, 48, 26), Corners.uniform(7), i % 4 == 0 ? GLASS : CLEAR);
            signal(now + i * 0.12, x + 4, y + 17 + wobble, 40, 7);
            canvas.polyline(graph, 0.65f, AQUA);
        }
    }

    private void signal(double now, float x, float y, float width, float amplitude) {
        for (int i = 0; i < graph.length / 2; i++) {
            double t = i / (graph.length / 2.0 - 1);
            graph[i * 2] = x + (float) t * width;
            double phase = t * 22 - (reduced ? 0 : now * 1.6);
            graph[i * 2 + 1] = y - amplitude * (float) (0.33 + 0.2 * Math.sin(phase)
                + 0.11 * Math.sin(phase * 3) + 0.17 * Math.pow(Math.sin(phase * 1.3), 14));
        }
    }

    private static Component metric(double value) {
        long tenths = Math.round(Math.max(0, value) * 10);
        return Component.literal(tenths / 10 + "." + tenths % 10);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && pointerInside) {
            expanded = !expanded;
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_R) {
            reduced = !reduced;
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}
