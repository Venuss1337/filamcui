package dev.wiktorfila.filamcui.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class TextBlockTest {
    /** Every character is one unit wide, so widths are easy to reason about. */
    private static final TextBlock.TextMeasurer MONOSPACE = (text, start, end) -> end - start;

    private static List<String> lines(String text, TextBlock block) {
        return block.lines().stream().map(line -> text.substring(line.start(), line.end())
            + (line.ellipsized() ? TextBlock.ELLIPSIS : "")).toList();
    }

    @Test
    void wrapsAtSpacesAndIgnoresTrailingSpaces() {
        String text = "Collect frame measurements while playing";
        TextBlock block = TextBlock.layout(text, MONOSPACE, 16, 0, false);
        assertEquals(List.of("Collect frame", "measurements", "while playing"), lines(text, block));
        assertEquals(13, block.width());
    }

    @Test
    void explicitNewlinesAndEmptyLinesAreKept() {
        String text = "One\n\nThree";
        assertEquals(List.of("One", "", "Three"), lines(text, TextBlock.layout(text, MONOSPACE, 100, 0, false)));
    }

    @Test
    void wordsWiderThanTheLineSplitBetweenGraphemes() {
        String text = "éééé";
        TextBlock block = TextBlock.layout(text, MONOSPACE, 3, 0, false);
        // Each "é" is two chars wide here, so a line of width 3 holds one cluster and never splits an accent.
        for (TextBlock.Line line : block.lines()) {
            assertEquals(2, line.end() - line.start());
        }
    }

    @Test
    void lineLimitsEndWithAnEllipsis() {
        String text = "alpha beta gamma delta";
        TextBlock block = TextBlock.layout(text, MONOSPACE, 10, 2, true);
        // The last line keeps as much of the continuing text as fits before the ellipsis, like CSS line-clamp.
        assertEquals(List.of("alpha beta", "gamma del…"), lines(text, block));
        assertTrue(block.truncated());

        TextBlock single = TextBlock.singleLine("A very long server name", MONOSPACE, 10, true);
        assertEquals(List.of("A very lo…"), lines("A very long server name", single));
        assertTrue(single.lines().getFirst().width() <= 10);
    }

    @Test
    void textThatFitsIsUnchanged() {
        TextBlock block = TextBlock.singleLine("Fits", MONOSPACE, 10, true);
        assertEquals(4, block.width());
        assertEquals(false, block.truncated());
    }
}
