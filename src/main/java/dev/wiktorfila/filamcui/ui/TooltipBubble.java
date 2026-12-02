package dev.wiktorfila.filamcui.ui;

import dev.wiktorfila.filamcui.geometry.Insets;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.text.TextStyle;

/**
 * The bubble the root shows for {@code element.tooltip(...)}: a title and an optional detail line in the theme's
 * tooltip style. Text is copied in when the tooltip changes, so the bubble never reads a live value while painting.
 */
final class TooltipBubble extends Element<TooltipBubble> {
    private static final float MAX_WIDTH = 160;
    private String title = "";
    private String detail = "";

    TooltipBubble() {
        pointerTransparent(true);
    }

    @Override
    protected Slot defaultSlot() {
        return Slots.TOOLTIP;
    }

    void setText(String nextTitle, String nextDetail) {
        String safeTitle = nextTitle == null ? "" : nextTitle;
        String safeDetail = nextDetail == null ? "" : nextDetail;
        if (safeTitle.equals(title) && safeDetail.equals(detail)) return;
        title = safeTitle;
        detail = safeDetail;
        markLayoutDirty();
    }

    private TextStyle titleFont(Theme theme) {
        return theme.font(TextRole.CAPTION_STRONG);
    }

    private TextStyle detailFont(Theme theme) {
        return theme.font(TextRole.CAPTION);
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        Theme theme = effectiveTheme();
        if (theme == null) return Size.ZERO;
        float width = Math.min(MAX_WIDTH, titleFont(theme).width(title));
        float height = lineHeight(titleFont(theme));
        if (!detail.isEmpty()) {
            width = Math.max(width, Math.min(MAX_WIDTH, detailFont(theme).width(detail)));
            height += 2 + lineHeight(detailFont(theme));
        }
        return constraints.clamp(width, height);
    }

    private static float lineHeight(TextStyle style) {
        return style.capHeight() + style.descent() + 1;
    }

    @Override
    protected void paint(PaintContext context) {
        super.paint(context);
        Theme theme = context.theme();
        Insets padding = layoutProperties().padding();
        float left = context.x() + padding.left();
        float top = context.y() + padding.top();
        TextStyle titleStyle = titleFont(theme);
        float baseline = top + titleStyle.capHeight();
        context.text(titleStyle, title, left, baseline, context.contentColor());
        if (!detail.isEmpty()) {
            TextStyle detailStyle = detailFont(theme);
            float detailBaseline = baseline + titleStyle.descent() + 3 + detailStyle.capHeight();
            context.text(detailStyle, detail, left, detailBaseline, theme.colors().textSecondary());
        }
    }
}
