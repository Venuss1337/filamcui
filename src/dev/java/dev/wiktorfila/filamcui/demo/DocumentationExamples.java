package dev.wiktorfila.filamcui.demo;

import dev.wiktorfila.filamcui.animation.Colors;
import dev.wiktorfila.filamcui.animation.Easing;
import dev.wiktorfila.filamcui.animation.MotionClock;
import dev.wiktorfila.filamcui.animation.Spring;
import dev.wiktorfila.filamcui.animation.Timeline;
import dev.wiktorfila.filamcui.geometry.Corners;
import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.render.Canvas;
import dev.wiktorfila.filamcui.render.Material;
import dev.wiktorfila.filamcui.text.TextStyle;
import dev.wiktorfila.filamcui.text.Typeface;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * The low-level drawing and motion code shown in docs/custom-rendering.md. It is compiled with the development
 * source set so the documentation cannot drift from the API. Keep the two in sync when either changes. The
 * framework examples are in the {@code docs} package next to this class.
 */
final class DocumentationExamples {
    private DocumentationExamples() {}

    // custom-rendering: draw a panel
    static final Typeface BODY = new Typeface(Identifier.fromNamespaceAndPath("yourmod", "font/body.ttf"));
    static final TextStyle LABEL = BODY.at(6.5f);
    static final Material GLASS = new Material(
        new Material.Gradient(0xA8262E3D, 0xC70F131B, 112), // top-left to bottom-right tint
        1f,     // opacity
        0.9f,   // frost: how much blurred scene shows through
        0.2f,   // grain
        new Material.Border(0.55f, 0x52FFFFFF),
        new Material.Shadow(20, 0, 8, 0x8C02040A),
        0.85f   // key light on the upper edge
    );

    static void panel(GuiGraphicsExtractor graphics, float[] frameTimes) {
        var canvas = new Canvas(graphics);
        var panel = new Rect(12, 12, 180, 80);
        canvas.surface(panel, Corners.uniform(12), GLASS);
        canvas.text(LABEL, "Frame time", 22, 22 + LABEL.capHeight(), 0xFFF3F6FA, Canvas.Align.LEFT);
        try (var clip = canvas.clip(new Rect(20, 30, 164, 54))) {
            canvas.area(frameTimes, 84, 0x336DA7EC);
            canvas.polyline(frameTimes, 1.2f, 0xFF6DA7EC);
        }
    }

    // custom-rendering: animate a value
    static final class Readout {
        private final MotionClock clock = new MotionClock();
        private final Spring shown = new Spring(0, 2.4, 1, 0);

        void frame(Canvas canvas, double measured, boolean changed, boolean reducedMotion) {
            double now = clock.tick(System.nanoTime(), Minecraft.getInstance().isWindowActive());
            if (changed) shown.target(measured, now, reducedMotion);
            double value = shown.advance(now, reducedMotion);
            canvas.text(LABEL, String.format("%.0f FPS", value), 20, 40, 0xFFFFFFFF, Canvas.Align.LEFT);
        }
    }

    // custom-rendering: a screen with an opening transition and hover feedback
    static final class ExampleScreen extends Screen {
        private final MotionClock clock = new MotionClock();
        private final Timeline open = new Timeline(List.of(
            new Timeline.Keyframe(0, 0, Easing.LINEAR),
            new Timeline.Keyframe(0.3, 1, Easing.EASE_OUT)));
        private final Spring hover = new Spring(0, 6, 1, 0);
        private boolean started;
        private boolean pointerInside;

        ExampleScreen() {
            super(Component.literal("Example"));
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
            double now = clock.tick(System.nanoTime(), minecraft.isWindowActive());
            if (!started) {
                started = true;
                open.play(now, 0, false);
            }
            float shown = (float) open.sample(now, false);
            Rect card = new Rect(width / 2f - 90, height / 2f - 40, 180, 80);
            boolean inside = mouseX >= card.x() && mouseX < card.right() && mouseY >= card.y() && mouseY < card.bottom();
            if (inside != pointerInside) {
                pointerInside = inside;
                hover.target(inside ? 1 : 0, now, false);
            }
            float lift = (float) hover.advance(now, false);

            var canvas = new Canvas(graphics);
            try (var fade = canvas.transform(0, (1 - shown) * 6 - lift * 2, 1, 1, shown)) {
                canvas.surface(card, Corners.uniform(14), GLASS);
                int ink = Colors.interpolate(0xFFB9C3CF, 0xFFFFFFFF, lift);
                canvas.text(LABEL, "Hover me", card.x() + card.width() / 2, card.y() + 44, ink, Canvas.Align.CENTER);
            }
        }
    }

    // custom-rendering: many chart columns in one draw
    static void columns(Canvas canvas, Rect plot, float[] milliseconds, float scale) {
        float[] xywh = new float[milliseconds.length * 4];
        int[] colors = new int[milliseconds.length];
        float width = plot.width() / milliseconds.length;
        for (int i = 0; i < milliseconds.length; i++) {
            float height = Math.min(1, milliseconds[i] / scale) * plot.height();
            xywh[i * 4] = plot.x() + i * width;
            xywh[i * 4 + 1] = plot.bottom() - height;
            xywh[i * 4 + 2] = width;
            xywh[i * 4 + 3] = height;
            colors[i] = milliseconds[i] >= 33.3f ? 0xFFF5B23D : 0xCC6DA7EC;
        }
        canvas.rectangles(xywh, colors, milliseconds.length);
    }
}
