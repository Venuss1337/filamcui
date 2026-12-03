package dev.wiktorfila.filamcui.demo.docs;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.Container;
import dev.wiktorfila.filamcui.components.Flex;
import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.FlexLayout;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.style.InteractionState;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.StyleSet;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Tone;
import dev.wiktorfila.filamcui.ui.CursorKind;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icons;
import dev.wiktorfila.filamcui.ui.KeyPress;
import dev.wiktorfila.filamcui.ui.PaintContext;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import java.util.function.IntConsumer;

/** docs/custom-components.md */
final class CustomComponentExamples {
    private CustomComponentExamples() {}

    // custom: composition
    static Flex statCard(String name, String value, String change, boolean better) {
        return card(
            text(name.toUpperCase()).role(TextRole.LABEL).tertiary(),
            text(value).role(TextRole.HEADLINE),
            text(change).role(TextRole.CAPTION).tone(better ? Tone.SUCCESS : Tone.DANGER)
        ).gap(3);
    }

    // custom: a drawn, interactive component
    static final Slot RATING_STAR = Slot.of("yourmod:rating_star", theme -> StyleSet.builder()
        .foreground(theme.colors().textDisabled())
        .hovered(hover -> hover.foreground(theme.colors().textSecondary()))
        .checked(checked -> checked.foreground(theme.colors().warning()))
        .build());

    /** Five stars: click or use the arrow keys to rate. */
    static final class Rating extends Element<Rating> {
        private int stars;
        private int hoveredStar = -1;
        private IntConsumer listener = value -> {};

        Rating() {
            label("Rating");
            setWantsFrames(true); // onFrame tracks the hovered star.
        }

        Rating onChange(IntConsumer value) {
            listener = value;
            return this;
        }

        @Override
        protected Slot defaultSlot() {
            return RATING_STAR;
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
            float side = effectiveTheme().sizes().icon();
            return constraints.clamp(side * 5 + 8, side);
        }

        @Override
        protected boolean onPointerDown(PointerEvent event) {
            if (!event.isPrimary()) return false;
            set(starAt(event.x()) + 1);
            return true;
        }

        @Override
        protected void onFrame() {
            super.onFrame();
            hoveredStar = isHovered() ? starAt(pointerX()) : -1;
        }

        @Override
        protected boolean onKey(KeyPress key) {
            if (key.isLeft() || key.isRight()) {
                set(Math.clamp(stars + (key.isRight() ? 1 : -1), 0, 5));
                return true;
            }
            return super.onKey(key);
        }

        @Override
        protected String narrationValue() {
            return stars + " of 5 stars";
        }

        private int starAt(float x) {
            return Math.clamp((int) (x / (width() / 5)), 0, 4);
        }

        private void set(int value) {
            stars = value;
            listener.accept(value);
        }

        @Override
        protected void paint(PaintContext context) {
            super.paint(context);
            float side = context.theme().sizes().icon();
            for (int i = 0; i < 5; i++) {
                int states = context.states() & ~InteractionState.HOVERED.bit();
                if (i < stars) states |= InteractionState.CHECKED.bit();
                if (i <= hoveredStar) states |= InteractionState.HOVERED.bit();
                // Each star resolves the slot's style for its own states, so themes can restyle the stars.
                int color = mainStyle().resolve(context.theme(), states).foregroundOr(context.contentColor());
                context.icon(Icons.STAR, context.x() + i * (side + 2), context.y(), side, color);
            }
        }
    }

    // custom: a container with its own layout
    static final class Toolbar extends Container<Toolbar> {
        private final FlexLayout layout = new FlexLayout(Axis.HORIZONTAL);

        Toolbar(Element<?>... items) {
            layout.setGap(4);
            add(items);
            styleSlot(Slots.WELL);
            padding(3);
        }

        @Override
        protected Size measureContent(Constraints constraints) {
            return layout.measure(children(), constraints);
        }

        @Override
        protected void arrangeContent(float x, float y, float width, float height) {
            layout.arrange(children(), x, y, width, height);
        }
    }
}
