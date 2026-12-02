package dev.wiktorfila.filamcui.text;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Text broken into lines that fit a width: the paragraph layout behind the {@code Text} component.
 *
 * <h2>Line breaking</h2>
 * <ol>
 *   <li>Explicit line breaks ({@code \n}) always start a new line.</li>
 *   <li>Within a paragraph, lines break at the opportunities given by {@link BreakIterator#getLineInstance},
 *   which follows the Unicode line breaking rules: after spaces and hyphens in Latin text, and between ideographs
 *   in Chinese or Japanese. Lines are filled greedily.</li>
 *   <li>A word wider than the whole line is split between grapheme clusters, so a long file name still wraps
 *   instead of overflowing, and no accent is separated from its letter.</li>
 *   <li>Spaces at the end of a line do not count towards its width.</li>
 * </ol>
 *
 * <h2>Truncation</h2>
 * With a line limit, the text stops after that many lines. With {@code ellipsis}, the last visible line is
 * shortened, again at grapheme boundaries, until it and "…" fit, and {@link Line#ellipsized} is set.
 *
 * <p>Measurement goes through a {@link TextMeasurer}, so this class is independent of fonts and testable.
 */
public final class TextBlock {
    public static final String ELLIPSIS = "…";

    /** One laid-out line: the characters [start, end) of the source, and its width without trailing spaces. */
    public record Line(int start, int end, float width, boolean ellipsized) {}

    /** Measures the width of [start, end) of a text in GUI units. */
    @FunctionalInterface
    public interface TextMeasurer {
        float width(CharSequence text, int start, int end);

        static TextMeasurer of(TextStyle style) {
            return (text, start, end) -> style.width(text.subSequence(start, end));
        }
    }

    private final List<Line> lines;
    private final float width;

    private TextBlock(List<Line> lines) {
        this.lines = List.copyOf(lines);
        float widest = 0;
        for (Line line : lines) widest = Math.max(widest, line.width());
        this.width = widest;
    }

    public List<Line> lines() {
        return lines;
    }

    /** Width of the widest line. */
    public float width() {
        return width;
    }

    /** True when lines were dropped or shortened to respect the line limit. */
    public boolean truncated() {
        return !lines.isEmpty() && lines.getLast().ellipsized();
    }

    /**
     * Lays out {@code text}. {@code maxWidth} may be infinite, which keeps each paragraph on one line.
     * {@code maxLines} of zero or less means no limit.
     */
    public static TextBlock layout(CharSequence text, TextMeasurer measurer, float maxWidth, int maxLines, boolean ellipsis) {
        List<Line> lines = new ArrayList<>();
        int paragraphStart = 0;
        for (int i = 0; i <= text.length(); i++) {
            if (i == text.length() || text.charAt(i) == '\n') {
                layoutParagraph(text, paragraphStart, i, measurer, maxWidth, lines);
                paragraphStart = i + 1;
            }
        }
        if (maxLines > 0 && lines.size() > maxLines) {
            List<Line> kept = new ArrayList<>(lines.subList(0, maxLines));
            if (ellipsis) {
                Line last = kept.removeLast();
                // The text continues past this line, so it gets an ellipsis even if it fits.
                kept.add(ellipsize(text, last.start(), lines.get(maxLines).end(), measurer, maxWidth, true));
            }
            return new TextBlock(kept);
        }
        if (ellipsis && maxLines == 1 && !lines.isEmpty() && lines.getFirst().width() > maxWidth) {
            Line only = lines.getFirst();
            return new TextBlock(List.of(ellipsize(text, only.start(), only.end(), measurer, maxWidth, false)));
        }
        return new TextBlock(lines);
    }

    /** A single line, shortened with an ellipsis when it is wider than {@code maxWidth}. */
    public static TextBlock singleLine(CharSequence text, TextMeasurer measurer, float maxWidth, boolean ellipsis) {
        int end = text.length();
        int newline = indexOf(text, '\n');
        if (newline >= 0) end = newline;
        float measured = measurer.width(text, 0, end);
        if (!ellipsis || measured <= maxWidth) {
            return new TextBlock(List.of(new Line(0, end, measured, newline >= 0 && ellipsis)));
        }
        return new TextBlock(List.of(ellipsize(text, 0, end, measurer, maxWidth, false)));
    }

    private static void layoutParagraph(CharSequence text, int start, int end, TextMeasurer measurer, float maxWidth,
                                        List<Line> lines) {
        if (start >= end) {
            lines.add(new Line(start, start, 0, false));
            return;
        }
        String paragraph = text.subSequence(start, end).toString();
        BreakIterator breaks = BreakIterator.getLineInstance(Locale.ROOT);
        breaks.setText(paragraph);

        int lineStart = start;
        int lastFit = -1;
        int boundary = breaks.following(0);
        while (boundary != BreakIterator.DONE) {
            int candidate = start + boundary;
            int visibleEnd = trimTrailingSpaces(text, lineStart, candidate);
            float candidateWidth = measurer.width(text, lineStart, visibleEnd);
            if (candidateWidth <= maxWidth) {
                lastFit = candidate;
                boundary = breaks.next();
                continue;
            }
            if (lastFit > lineStart) {
                // The previous opportunity fitted: end the line there and try this word on the next line.
                int lineEnd = trimTrailingSpaces(text, lineStart, lastFit);
                lines.add(new Line(lineStart, lineEnd, measurer.width(text, lineStart, lineEnd), false));
                lineStart = lastFit;
                lastFit = -1;
                continue;
            }
            // A single word wider than the line: split it between grapheme clusters.
            int split = longestFittingPrefix(text, lineStart, visibleEnd, measurer, maxWidth);
            lines.add(new Line(lineStart, split, measurer.width(text, lineStart, split), false));
            lineStart = split;
            lastFit = -1;
        }
        int visibleEnd = trimTrailingSpaces(text, lineStart, end);
        if (lineStart < end || lines.isEmpty()) {
            lines.add(new Line(lineStart, visibleEnd, measurer.width(text, lineStart, visibleEnd), false));
        }
    }

    /** End of the longest grapheme-aligned prefix of [start, end) that fits, but always at least one cluster. */
    private static int longestFittingPrefix(CharSequence text, int start, int end, TextMeasurer measurer, float maxWidth) {
        BreakIterator clusters = BreakIterator.getCharacterInstance(Locale.ROOT);
        String segment = text.subSequence(start, end).toString();
        clusters.setText(segment);
        int first = clusters.following(0);
        int best = start + (first == BreakIterator.DONE ? segment.length() : first);
        for (int boundary = clusters.next(); boundary != BreakIterator.DONE; boundary = clusters.next()) {
            if (measurer.width(text, start, start + boundary) > maxWidth) break;
            best = start + boundary;
        }
        return best;
    }

    private static Line ellipsize(CharSequence text, int start, int end, TextMeasurer measurer, float maxWidth,
                                  boolean continues) {
        int visibleEnd = trimTrailingSpaces(text, start, end);
        float ellipsisWidth = measurer.width(ELLIPSIS, 0, ELLIPSIS.length());
        float full = measurer.width(text, start, visibleEnd);
        if (!continues && full <= maxWidth) return new Line(start, visibleEnd, full, false);

        BreakIterator clusters = BreakIterator.getCharacterInstance(Locale.ROOT);
        String segment = text.subSequence(start, visibleEnd).toString();
        clusters.setText(segment);
        int best = start;
        for (int boundary = clusters.next(); boundary != BreakIterator.DONE; boundary = clusters.next()) {
            int candidate = trimTrailingSpaces(text, start, start + boundary);
            if (measurer.width(text, start, candidate) + ellipsisWidth > maxWidth) break;
            best = candidate;
        }
        return new Line(start, best, measurer.width(text, start, best) + ellipsisWidth, true);
    }

    private static int trimTrailingSpaces(CharSequence text, int start, int end) {
        while (end > start && Character.isWhitespace(text.charAt(end - 1))) end--;
        return end;
    }

    private static int indexOf(CharSequence text, char wanted) {
        for (int i = 0; i < text.length(); i++) if (text.charAt(i) == wanted) return i;
        return -1;
    }
}
