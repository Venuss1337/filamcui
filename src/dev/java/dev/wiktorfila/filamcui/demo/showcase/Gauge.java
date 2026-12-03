package dev.wiktorfila.filamcui.demo.showcase;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.Motion;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.render.Canvas;
import dev.wiktorfila.filamcui.style.InteractionState;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.ui.CursorKind;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.KeyPress;
import dev.wiktorfila.filamcui.ui.PaintContext;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import java.util.function.Consumer;

/**
 * A custom component written only against the public API, as the custom components guide describes: an arc
 * gauge that you drag to set. It shows each extension point once:
 *
 * <ul>
 *   <li>{@link #measureContent}: its natural size.</li>
 *   <li>{@link #paint}: drawing with theme colors and fonts from the paint context.</li>
 *   <li>{@link #onPointerDown} and {@link #onPointerDrag}: dragging, with the pointer captured by returning true.</li>
 *   <li>{@link #onKey}: keyboard control while focused, after {@link #defaultFocusable}.</li>
 *   <li>An {@link AnimatedFloat} for the needle, so changes glide and respect reduced motion.</li>
 *   <li>{@link #narrationRole} and {@link #narrationValue} for the narrator.</li>
 * </ul>
 */
final class Gauge extends Element<Gauge> {
    private static final int SEGMENTS = 40;
    private static final double START = Math.toRadians(150);
    private static final double SWEEP = Math.toRadians(240);
    private final AnimatedFloat needle = new AnimatedFloat(0.4f, Motion.GLIDE);
    private final float[] arc = new float[(SEGMENTS + 1) * 2];
    private final String label;
    private float value = 0.4f;
    private Consumer<Float> listener;

    Gauge(String label) {
        this.label = label;
        label(label);
    }

    Gauge onChange(Consumer<Float> listener) {
        this.listener = listener;
        return this;
    }

    private void set(float next) {
        value = Math.clamp(next, 0, 1);
        if (listener != null) listener.accept(value);
    }

    @Override
    protected boolean defaultFocusable() {
        return true;
    }

    @Override
    protected CursorKind cursorKind() {
        return CursorKind.POINTER;
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return constraints.clamp(72, 64);
    }

    @Override
    protected boolean onPointerDown(PointerEvent event) {
        if (!event.isPrimary()) return false;
        setFromPointer(event);
        return true;
    }

    @Override
    protected void onPointerDrag(PointerEvent event) {
        setFromPointer(event);
    }

    /** The angle from the dial's centre to the pointer, mapped onto the 240 degree sweep. */
    private void setFromPointer(PointerEvent event) {
        double dx = event.x() - width() / 2;
        double dy = event.y() - height() * 0.58;
        double angle = Math.atan2(dy, dx) - START;
        while (angle < 0) angle += Math.PI * 2;
        if (angle > SWEEP) angle = angle - SWEEP < (Math.PI * 2 - SWEEP) / 2 ? SWEEP : 0;
        set((float) (angle / SWEEP));
    }

    @Override
    protected boolean onKey(KeyPress key) {
        if (isFocused() && (key.isLeft() || key.isRight() || key.isUp() || key.isDown())) {
            set(value + (key.isRight() || key.isUp() ? 0.05f : -0.05f));
            return true;
        }
        return super.onKey(key);
    }

    @Override
    protected String narrationRole() {
        return "dial";
    }

    @Override
    protected String narrationValue() {
        return Math.round(value * 100) + " percent";
    }

    @Override
    protected void paint(PaintContext context) {
        super.paint(context);
        needle.animateTo(value, context);
        float shown = Math.clamp(needle.value(context), 0, 1);
        var colors = context.theme().colors();
        float centerX = context.centerX();
        float centerY = context.y() + context.height() * 0.58f;
        float radius = Math.min(context.width(), context.height()) * 0.42f;

        drawArc(context, centerX, centerY, radius, 1, 3, colors.border());
        if (shown > 0.005f) drawArc(context, centerX, centerY, radius, shown, 3, colors.accent());

        var font = context.theme().font(TextRole.HEADLINE);
        context.text(font, Math.round(shown * 100) + "", centerX, centerY + font.capHeight() / 2, colors.text(), Canvas.Align.CENTER);
        var small = context.theme().font(TextRole.LABEL);
        context.text(small, label, centerX, context.bottom() - 2, colors.textTertiary(), Canvas.Align.CENTER);
        if (context.is(InteractionState.FOCUSED)) {
            drawArc(context, centerX, centerY, radius + 4, 1, 0.75f, colors.focusRing());
        }
    }

    private void drawArc(PaintContext context, float centerX, float centerY, float radius, float fraction, float width, int color) {
        int segments = Math.max(2, Math.round(SEGMENTS * fraction));
        float[] points = segments == SEGMENTS ? arc : new float[(segments + 1) * 2];
        for (int i = 0; i <= segments; i++) {
            double angle = START + SWEEP * fraction * i / segments;
            points[i * 2] = centerX + (float) Math.cos(angle) * radius;
            points[i * 2 + 1] = centerY + (float) Math.sin(angle) * radius;
        }
        context.polyline(points, width, color);
    }
}
