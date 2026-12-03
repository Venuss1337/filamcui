package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.MotionSpec;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Anchor;
import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.FlexLayout;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Tone;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icon;
import dev.wiktorfila.filamcui.ui.Icons;
import dev.wiktorfila.filamcui.ui.OverlayPlacement;
import dev.wiktorfila.filamcui.ui.UiRoot;
import java.util.Objects;

/**
 * Brief notifications that appear in a corner and leave on their own: "Settings saved", "Copied address".
 *
 * <pre>{@code
 * Toasts.show(root, Tone.SUCCESS, "Saved");
 * Toasts.show(root, Tone.DANGER, "Could not connect", "The server did not respond.");
 * }</pre>
 *
 * <p>Toasts stack in the bottom right corner, newest at the bottom, and stay 4 seconds, or longer while the pointer
 * rests on them. They never take focus or block input around them. Each interface has its own stack.
 */
public final class Toasts {
    private static final double DURATION = 4;

    private Toasts() {}

    public static void show(UiRoot root, Tone tone, String title) {
        show(root, tone, title, null);
    }

    public static void show(UiRoot root, Tone tone, String title, String message) {
        Objects.requireNonNull(root);
        root.service(ToastStack.class, ToastStack::new).add(new Toast(tone, title, message));
    }

    /**
     * The per-interface column of toasts. Its overlay opens with the first toast and stays open, empty and
     * invisible between toasts, for the life of the interface: closing and reopening it would race with its own
     * exit animation when toasts arrive in quick succession. It is passive, so it never affects Escape or focus.
     */
    static final class ToastStack extends Container<ToastStack> {
        private final UiRoot root;
        private final FlexLayout column = new FlexLayout(Axis.VERTICAL);
        private boolean shown;

        ToastStack(UiRoot root) {
            this.root = root;
            column.setGap(6);
            column.setAlignItems(Align.END);
            setWantsFrames(true);
        }

        void add(Toast toast) {
            addChild(toast);
            if (!shown) {
                shown = true;
                root.show(this, OverlayPlacement.screen(Anchor.BOTTOM_RIGHT, 10)).passive();
            }
        }

        @Override
        protected void onFrame() {
            super.onFrame();
            for (Element<?> child : children()) {
                if (child instanceof Toast toast && toast.finished()) {
                    removeChild(toast);
                    break;
                }
            }
        }

        @Override
        protected Size measureContent(Constraints constraints) {
            return column.measure(children(), constraints);
        }

        @Override
        protected void arrangeContent(float x, float y, float width, float height) {
            column.arrange(children(), x, y, width, height);
        }
    }

    /** One notification. It slides in, waits, and fades out; hovering pauses the wait. */
    static final class Toast extends Container<Toast> {
        private final FlexLayout row = new FlexLayout(Axis.HORIZONTAL);
        private final AnimatedFloat presence = new AnimatedFloat(0, MotionSpec.INSTANT);
        private double shownFor;
        private double lastTime = Double.NaN;
        private boolean leaving;

        Toast(Tone tone, String title, String message) {
            row.setGap(7);
            row.setAlignItems(Align.START);
            Flex text = new Flex(Axis.VERTICAL).gap(2);
            text.add(new Text(title).role(TextRole.BODY_STRONG).singleLine());
            if (message != null && !message.isEmpty()) text.add(new Text(message).role(TextRole.CAPTION).secondary().maxLines(2));
            text.maxWidth(200).shrink(1);
            addChild(new IconView(iconFor(tone)).tone(tone).margin(0.5f, 0, 0, 0));
            addChild(text);
            label(title);
            setWantsFrames(true);
        }

        private static Icon iconFor(Tone tone) {
            return switch (tone) {
                case SUCCESS -> Icons.SUCCESS;
                case WARNING -> Icons.WARNING;
                case DANGER -> Icons.ERROR;
                case NEUTRAL, ACCENT -> Icons.INFO;
            };
        }

        @Override
        protected Slot defaultSlot() {
            return Slots.TOAST;
        }

        boolean finished() {
            return leaving && !presence.isAnimating() && presence.target() == 0;
        }

        @Override
        protected void onFrame() {
            super.onFrame();
            if (root() == null) return;
            double now = root().now();
            if (Double.isNaN(lastTime)) {
                lastTime = now;
                presence.setSpec(effectiveTheme().motion().enter());
                presence.animateTo(1, root());
            }
            if (!isHovered()) shownFor += now - lastTime;
            lastTime = now;
            if (!leaving && shownFor >= DURATION) {
                leaving = true;
                presence.setSpec(effectiveTheme().motion().fade());
                presence.animateTo(0, root());
            }
            float shown = Math.clamp(presence.value(root()), 0, 1);
            opacity(shown);
            translate((1 - shown) * 12, 0);
        }

        @Override
        protected Size measureContent(Constraints constraints) {
            return row.measure(children(), constraints);
        }

        @Override
        protected void arrangeContent(float x, float y, float width, float height) {
            row.arrange(children(), x, y, width, height);
        }
    }
}
