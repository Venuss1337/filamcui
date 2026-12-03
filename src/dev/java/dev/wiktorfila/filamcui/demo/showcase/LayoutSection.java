package dev.wiktorfila.filamcui.demo.showcase;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.Flex;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Anchor;
import dev.wiktorfila.filamcui.layout.Justify;
import dev.wiktorfila.filamcui.layout.Track;
import dev.wiktorfila.filamcui.state.State;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.ui.Element;
import java.util.List;
import java.util.Locale;

/** Rows and columns, grids, and absolute positioning, with live controls. */
final class LayoutSection {
    private LayoutSection() {}

    static Element<?> build() {
        State<Justify> justify = State.of(Justify.START);
        State<Align> align = State.of(Align.CENTER);
        State<Float> gap = State.of(6f);
        State<Boolean> wrap = State.of(false);

        Flex playground = row(box("Item one", 54, 18), box("Two", 34, 28), box("Grows", 40, 18).grow(1), box("Four", 48, 12))
            .padding(6).styleSlot(Slots.WELL).height(54);
        playground.watch(justify, playground::justify)
            .watch(align, playground::align)
            .watch(gap, value -> playground.gap(value))
            .watch(wrap, playground::wrap);

        var controls = grid(
            labelled("Justify", segmented(List.of(Justify.START, Justify.CENTER, Justify.END, Justify.SPACE_BETWEEN),
                LayoutSection::name).bind(justify)),
            labelled("Align", segmented(List.of(Align.START, Align.CENTER, Align.END, Align.STRETCH), LayoutSection::name).bind(align)),
            labelled("Gap", slider(0, 16).step(1).bind(gap).format(value -> Math.round(value) + "")),
            labelled("Wrap", toggle().bind(wrap))
        ).columns(Track.flex(1), Track.flex(1)).gap(8, 14);

        var cards = grid(
            tile("Village", "312 blocks north", 1), tile("Nether portal", "Overworld spawn", 1), tile("Base", "Home", 2),
            tile("Stronghold", "Unexplored", 1), tile("Ocean monument", "Far east", 1), tile("Trial chamber", "Below spawn", 1)
        ).responsiveColumns(92).gap(8);

        var anchors = stack(
            text("Absolute").role(TextRole.CAPTION_STRONG).anchor(Anchor.CENTER),
            badge("Top left").anchor(Anchor.TOP_LEFT).margin(5),
            badge("Top right").anchor(Anchor.TOP_RIGHT).margin(5),
            badge("Bottom left").anchor(Anchor.BOTTOM_LEFT).margin(5),
            badge("Bottom right").anchor(Anchor.BOTTOM_RIGHT).margin(5),
            badge("3").anchor(Anchor.CENTER).translate(34, -10)
        ).styleSlot(Slots.WELL).height(76).fillWidth();

        return Blocks.page("Layout", "Rows, columns and grids lay out content; absolute positioning places it exactly.",
            Blocks.group("Flexbox", "Change the controls: the row reflows immediately.", column(controls, playground).gap(10)),
            Blocks.group("Responsive grid", "As many columns of at least 92 units as fit. Resize the window.", cards),
            Blocks.group("Absolute positioning", "Anchors to corners and the centre, plus a visual offset.", anchors));
    }

    private static Element<?> box(String text, float width, float height) {
        return stack(text(text).role(TextRole.CAPTION_STRONG)).center()
            .style(s -> s.background(0x4D6DA7EC, 0x336DA7EC, 90).border(0.5f, 0x806DA7EC).radius(4))
            .minWidth(width).minHeight(height).padding(2, 5);
    }

    private static Element<?> labelled(String name, Element<?> control) {
        return column(caption(name), control).gap(3).align(Align.START);
    }

    private static Element<?> tile(String title, String subtitle, int span) {
        return column(text(title).role(TextRole.BODY_STRONG), caption(subtitle)).gap(2).styleSlot(Slots.CARD).padding(8)
            .span(span, 1);
    }

    private static String name(Enum<?> value) {
        String text = value.name().toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
