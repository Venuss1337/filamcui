package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import dev.wiktorfila.filamcui.animation.MotionSpec;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.ui.CursorKind;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icons;
import dev.wiktorfila.filamcui.ui.KeyPress;
import dev.wiktorfila.filamcui.ui.PaintContext;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import java.util.Objects;

/**
 * An expandable section: a header that opens and closes the content below it, such as "Advanced settings".
 *
 * <p>The content's height animates on the glide spring; it is clipped while it grows and fades in as it opens, so
 * nothing overlaps. The header is a button: click it, or press Enter or Space while focused. Under reduced motion
 * the section opens immediately.
 */
public final class Disclosure extends ValueControl<Boolean, Disclosure> {
    private final Header header;
    private final Element<?> content;
    private final AnimatedFloat openness = new AnimatedFloat(0, MotionSpec.INSTANT);

    public Disclosure(String title, Element<?> content) {
        super(false);
        this.header = new Header(Objects.requireNonNull(title));
        this.content = Objects.requireNonNull(content);
        addChild(header);
        addChild(content);
    }

    @Override
    protected boolean defaultFocusable() {
        return false;
    }

    @Override
    protected void valueShown(Boolean open, boolean first) {
        if (first || root() == null) openness.snapTo(open ? 1 : 0);
        else {
            openness.setSpec(effectiveTheme().motion().glide());
            openness.animateTo(open ? 1 : 0, root());
        }
        markLayoutDirty();
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        // While the height animates, the layout changes every frame.
        if (openness.isAnimating()) markLayoutDirty();
        float t = root() != null ? Math.clamp(openness.value(root()), 0, 1) : 0;
        content.opacity(t);
    }

    private float openFraction() {
        return root() != null ? Math.clamp(openness.value(root()), 0, 1.1f) : (Boolean.TRUE.equals(value()) ? 1 : 0);
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        float width = constraints.hasBoundedWidth() ? constraints.maxWidth() : header.measure(Constraints.UNBOUNDED).width();
        Size head = header.measure(new Constraints(width, width, 0, Constraints.INFINITE));
        float fraction = openFraction();
        float bodyHeight = 0;
        if (fraction > 0.001f) {
            Size body = content.measure(new Constraints(head.width(), head.width(), 0, Constraints.INFINITE));
            bodyHeight = body.height() * fraction;
        }
        return constraints.clamp(head.width(), head.height() + bodyHeight);
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        Size head = header.measure(new Constraints(width, width, 0, Constraints.INFINITE));
        header.place(x, y, width, head.height());
        Size body = content.measure(new Constraints(width, width, 0, Constraints.INFINITE));
        content.visible(openFraction() > 0.001f);
        content.place(x, y + head.height(), width, body.height());
    }

    @Override
    protected boolean clipsChildren() {
        return true;
    }

    /** The clickable header row with the title and an arrow. */
    private final class Header extends Element<Header> {
        private final String title;

        Header(String title) {
            this.title = title;
            label(title);
        }

        @Override
        protected Slot defaultSlot() {
            return Slots.LIST_ITEM;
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
            Theme theme = effectiveTheme();
            float height = theme != null ? theme.sizes().controlMedium() - layoutProperties().padding().vertical() : 12;
            float width = theme != null ? theme.font(TextRole.BODY_STRONG).width(title) + 14 : 60;
            return constraints.clamp(width, Math.max(0, height));
        }

        @Override
        protected boolean onPointerDown(PointerEvent event) {
            return event.isPrimary();
        }

        @Override
        protected void onPointerUp(PointerEvent event, boolean inside) {
            if (inside) flip();
        }

        @Override
        protected boolean onKey(KeyPress key) {
            if (key.isActivation() && isFocused()) {
                flip();
                return true;
            }
            return false;
        }

        private void flip() {
            playClickSound();
            commit(!Boolean.TRUE.equals(Disclosure.this.value()));
        }

        @Override
        protected String narrationRole() {
            return "disclosure";
        }

        @Override
        protected String narrationValue() {
            return Boolean.TRUE.equals(Disclosure.this.value()) ? "expanded" : "collapsed";
        }

        @Override
        protected void paint(PaintContext context) {
            super.paint(context);
            Theme theme = context.theme();
            var padding = layoutProperties().padding();
            var font = theme.font(TextRole.BODY_STRONG);
            float side = 6;
            float t = Math.clamp(openness.value(context), 0, 1);
            int color = theme.colors().textSecondary();
            float iconX = context.x() + padding.left();
            try (var right = context.fade(1 - t)) {
                context.icon(Icons.CHEVRON_RIGHT, iconX, context.centerY() - side / 2, side, color);
            }
            try (var down = context.fade(t)) {
                context.icon(Icons.CHEVRON_DOWN, iconX, context.centerY() - side / 2, side, color);
            }
            context.text(font, title, iconX + side + 5, PaintContext.centeredBaseline(context.y(), context.height(), font), context.contentColor());
        }
    }
}
