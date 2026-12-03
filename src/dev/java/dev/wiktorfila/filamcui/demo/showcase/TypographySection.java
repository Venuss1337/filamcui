package dev.wiktorfila.filamcui.demo.showcase;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Track;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.ui.Element;

/** The type scale, wrapping and truncation, tabular figures and fallback for scripts the bundled fonts lack. */
final class TypographySection {
    private TypographySection() {}

    static Element<?> build() {
        var scale = column(
            scaleRow("Display", text("144").role(TextRole.DISPLAY)),
            scaleRow("Headline", text("Frame time").role(TextRole.HEADLINE)),
            scaleRow("Title", text("Server settings").role(TextRole.TITLE)),
            scaleRow("Heading", text("Audio and video").role(TextRole.HEADING)),
            scaleRow("Body", text("Interface text in Inter Regular").role(TextRole.BODY)),
            scaleRow("Body strong", text("Setting names and labels").role(TextRole.BODY_STRONG)),
            scaleRow("Value", text("16.67 ms").role(TextRole.VALUE)),
            scaleRow("Caption", text("Hints, descriptions and details").role(TextRole.CAPTION).secondary()),
            scaleRow("Label", text("GROUP LABEL").role(TextRole.LABEL).tertiary())
        ).gap(7);

        String paragraph = "Text wraps at word boundaries following the Unicode line breaking rules, keeps trailing "
            + "spaces out of the measured width, and splits words longer than the line between grapheme clusters "
            + "so accents never separate from their letters.";
        var wrapping = grid(
            column(caption("Wrapped").tertiary(), text(paragraph).secondary()).gap(3),
            column(caption("Two lines, then an ellipsis").tertiary(), text(paragraph).secondary().maxLines(2),
                caption("Single line").tertiary().margin(6, 0, 0, 0), text(paragraph).singleLine()).gap(3)
        ).columns(Track.flex(1), Track.flex(1)).gap(14);

        var figures = row(
            column(caption("Tabular figures"), text("1 111 111").role(TextRole.VALUE), text("8 888 888").role(TextRole.VALUE)).gap(2),
            column(caption("Live, same width"), text(() -> String.format(java.util.Locale.ROOT, "%06.2f ms",
                (System.nanoTime() / 1e7) % 1000)).role(TextRole.VALUE)).gap(2)
        ).gap(24).align(Align.START);

        var fallback = column(
            text("Ελληνικά: Γεια σου κόσμε — covered by Inter"),
            text("Русский: Привет, мир — drawn with Minecraft's font"),
            text("日本語: こんにちは世界 — drawn with Minecraft's font"),
            caption("Characters missing from the bundled Inter subsets fall back to Minecraft's font at the same cap "
                + "height and baseline, run by run, so no character ever disappears.")
        ).gap(5);

        return Blocks.page("Typography", "Inter, the typeface FilaScope uses, with a nine-step scale and Minecraft's font as fallback.",
            Blocks.group("Type scale", null, scale),
            Blocks.group("Paragraphs", null, wrapping),
            Blocks.group("Numbers", "Digits are tabular, so changing values never shift their neighbours.", figures),
            Blocks.group("Other scripts", null, fallback));
    }

    private static Element<?> scaleRow(String name, Element<?> sample) {
        return row(caption(name).width(70).shrink(0), sample).gap(10).align(Align.BASELINE);
    }
}
