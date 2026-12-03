package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.render.Canvas;
import dev.wiktorfila.filamcui.state.Observable;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.style.Tone;
import dev.wiktorfila.filamcui.text.TextBlock;
import dev.wiktorfila.filamcui.text.TextStyle;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.PaintContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Text: one line or a wrapped paragraph.
 *
 * <h2>Font</h2>
 * In order of precedence: an explicit {@link #font(TextStyle)}; a {@link #role(TextRole)} from the theme; the font
 * of the nearest styled ancestor, so a label inside a button uses the button's font; otherwise the theme's body
 * text.
 *
 * <h2>Color</h2>
 * An explicit {@link #color(int)}, a theme role through {@link #secondary()}, {@link #tertiary()} or
 * {@link #tone(Tone)}, or by default the inherited content color, so text inside a button follows its hover color.
 *
 * <h2>Wrapping</h2>
 * Text wraps to the width it is given and grows in height. {@link #maxLines} limits it, ending with an ellipsis.
 * {@link #singleLine()} keeps one line, truncated with an ellipsis when it does not fit. See {@link TextBlock} for
 * the line-breaking rules.
 *
 * <h2>Live text</h2>
 * {@code Ui.text(() -> ...)} and {@code Ui.text(observable)} update themselves. A change that keeps the same width,
 * such as a counter in tabular digits, repaints without a new layout.
 */
public final class Text extends Element<Text> {
    private enum ColorSource { INHERIT, EXPLICIT, PRIMARY, SECONDARY, TERTIARY, DISABLED, TONE }

    private String text;
    private TextStyle font;
    private TextRole role;
    private ColorSource colorSource = ColorSource.INHERIT;
    private int explicitColor;
    private Tone tone = Tone.NEUTRAL;
    private int maxLines;
    private boolean singleLine;
    private Canvas.Align align = Canvas.Align.LEFT;
    private float lineHeight = Float.NaN;

    // The layout of the last measurement, reused when painting.
    private TextBlock block;
    private TextStyle blockFont;
    private float blockWidth = -1;
    private final List<String> lineStrings = new ArrayList<>();

    public Text(String text) {
        this.text = Objects.requireNonNull(text);
    }

    /** Text that follows a getter, checked once per frame. */
    public Text(Supplier<? extends CharSequence> source) {
        this("");
        watch(() -> String.valueOf(source.get()), this::text);
    }

    /** Text that follows an observable. */
    public Text(Observable<?> source) {
        this("");
        watch(source, value -> text(String.valueOf(value)));
    }

    public String text() {
        return text;
    }

    /** Changes the text. A change that keeps the same single-line width repaints without a new layout. */
    public Text text(String next) {
        Objects.requireNonNull(next);
        if (next.equals(text)) return this;
        boolean sameWidth = false;
        if (block != null && blockFont != null && block.lines().size() == 1 && next.indexOf('\n') < 0 && !text.isEmpty()) {
            float oldWidth = blockFont.width(text);
            float newWidth = blockFont.width(next);
            sameWidth = Math.abs(oldWidth - newWidth) < 1e-3f && newWidth <= blockWidth;
        }
        text = next;
        if (sameWidth) {
            lineStrings.clear();
            lineStrings.add(next);
            block = TextBlock.singleLine(next, TextBlock.TextMeasurer.of(blockFont), Float.POSITIVE_INFINITY, false);
        } else {
            block = null;
            markLayoutDirty();
        }
        return this;
    }

    public Text font(TextStyle style) {
        font = style;
        return changed();
    }

    public Text role(TextRole value) {
        role = value;
        return changed();
    }

    public Text color(int argb) {
        colorSource = ColorSource.EXPLICIT;
        explicitColor = argb;
        return this;
    }

    /** The theme's primary text color, ignoring the inherited content color. */
    public Text primary() { colorSource = ColorSource.PRIMARY; return this; }
    /** The theme's secondary text color, for descriptions. */
    public Text secondary() { colorSource = ColorSource.SECONDARY; return this; }
    /** The theme's tertiary text color, for hints and labels. */
    public Text tertiary() { colorSource = ColorSource.TERTIARY; return this; }
    public Text disabledColor() { colorSource = ColorSource.DISABLED; return this; }

    /** The color of a tone. Pair status colors with words, never color alone. */
    public Text tone(Tone value) {
        colorSource = ColorSource.TONE;
        tone = Objects.requireNonNull(value);
        return this;
    }

    /** Limits wrapping to this many lines, ending with an ellipsis. Zero means no limit. */
    public Text maxLines(int lines) {
        if (lines < 0) throw new IllegalArgumentException("Line limit must not be negative");
        maxLines = lines;
        return changed();
    }

    /** One line, truncated with an ellipsis when it does not fit. */
    public Text singleLine() {
        singleLine = true;
        return changed();
    }

    public Text align(Canvas.Align value) {
        align = Objects.requireNonNull(value);
        return this;
    }

    public Text center() {
        return align(Canvas.Align.CENTER);
    }

    /** Distance between wrapped lines as a multiple of the font size. The theme's typography sets the default. */
    public Text lineHeight(float multiplier) {
        lineHeight = multiplier;
        return changed();
    }

    private Text changed() {
        block = null;
        markLayoutDirty();
        return this;
    }

    @Override
    protected String defaultLabel() {
        return text;
    }

    /** The font in effect, following the precedence described on the class. */
    public TextStyle effectiveFont() {
        if (font != null) return font;
        Theme theme = effectiveTheme();
        if (theme == null) throw new IllegalStateException("Text needs a theme: attach it to an interface first");
        if (role != null) return theme.font(role);
        for (Element<?> node = parent(); node != null; node = node.parent()) {
            TextStyle inherited = node.contentFont();
            if (inherited != null) return inherited;
        }
        return theme.font(TextRole.BODY);
    }

    private float lineAdvance(TextStyle style) {
        float multiplier = Float.isNaN(lineHeight) ? effectiveLineHeight() : lineHeight;
        return style.size() * multiplier;
    }

    private float effectiveLineHeight() {
        Theme theme = effectiveTheme();
        return theme != null ? theme.typography().lineHeight() : 1.4f;
    }

    /**
     * The height of a single line box. Single lines are only as tall as the text needs, so labels centre well in
     * controls; wrapped paragraphs use the full line height for comfortable reading.
     */
    private float singleLineHeight(TextStyle style) {
        return style.size() * Math.min(1.25f, effectiveLineHeight());
    }

    /** A column short of space shrinks other children, never text: squeezed lines would overlap what follows. */
    @Override
    public boolean keepsContentHeight() {
        return true;
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        if (effectiveTheme() == null) return Size.ZERO;
        TextStyle style = effectiveFont();
        float available = constraints.maxWidth();
        layoutText(style, available);
        int lines = Math.max(1, block.lines().size());
        float height = lines == 1 ? singleLineHeight(style) : lineAdvance(style) * (lines - 1) + singleLineHeight(style);
        return constraints.clamp(block.width(), height);
    }

    private void layoutText(TextStyle style, float available) {
        if (block != null && style.equals(blockFont) && available == blockWidth) return;
        TextBlock.TextMeasurer measurer = TextBlock.TextMeasurer.of(style);
        if (singleLine) {
            block = TextBlock.singleLine(text, measurer, available, true);
        } else {
            block = TextBlock.layout(text, measurer, available, maxLines, true);
        }
        blockFont = style;
        blockWidth = available;
        lineStrings.clear();
        for (TextBlock.Line line : block.lines()) {
            String content = text.substring(line.start(), line.end());
            lineStrings.add(line.ellipsized() ? content + TextBlock.ELLIPSIS : content);
        }
    }

    @Override
    protected float contentBaseline() {
        if (effectiveTheme() == null) return Float.NaN;
        TextStyle style = effectiveFont();
        return firstBaseline(style);
    }

    /** Capitals are centred optically in the first line box. */
    private float firstBaseline(TextStyle style) {
        return (singleLineHeight(style) + style.capHeight()) / 2;
    }

    @Override
    protected void paint(PaintContext context) {
        super.paint(context);
        if (block == null || text.isEmpty()) return;
        TextStyle style = blockFont;
        int color = resolveColor(context);
        var padding = layoutProperties().padding();
        float left = context.x() + padding.left();
        float contentWidth = context.width() - padding.horizontal();
        float baseline = context.y() + padding.top() + firstBaseline(style);
        float advance = lineAdvance(style);
        List<TextBlock.Line> lines = block.lines();
        for (int i = 0; i < lines.size() && i < lineStrings.size(); i++) {
            float lineWidth = lines.get(i).width();
            float x = switch (align) {
                case LEFT -> left;
                case CENTER -> left + (contentWidth - lineWidth) / 2;
                case RIGHT -> left + contentWidth - lineWidth;
            };
            context.text(style, lineStrings.get(i), x, baseline, color);
            baseline += advance;
        }
    }

    private int resolveColor(PaintContext context) {
        var colors = context.theme().colors();
        int color = switch (colorSource) {
            case INHERIT -> context.contentColor();
            case EXPLICIT -> explicitColor;
            case PRIMARY -> colors.text();
            case SECONDARY -> colors.textSecondary();
            case TERTIARY -> colors.textTertiary();
            case DISABLED -> colors.textDisabled();
            case TONE -> colors.tone(tone);
        };
        if (isDisabled() && colorSource != ColorSource.INHERIT) color = colors.textDisabled();
        return color;
    }
}
