package dev.wiktorfila.filamcui.demo.docs;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.ButtonVariant;
import dev.wiktorfila.filamcui.components.Flex;
import dev.wiktorfila.filamcui.components.Grid;
import dev.wiktorfila.filamcui.components.ScrollView;
import dev.wiktorfila.filamcui.components.Series;
import dev.wiktorfila.filamcui.components.Stack;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Anchor;
import dev.wiktorfila.filamcui.layout.Justify;
import dev.wiktorfila.filamcui.layout.Track;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Tone;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icons;
import java.util.List;
import net.minecraft.resources.Identifier;

/** docs/layout.md, docs/flex.md, docs/grid.md and docs/absolute.md */
final class LayoutExamples {
    private LayoutExamples() {}

    static final Identifier PREVIEW = Identifier.fromNamespaceAndPath("yourmod", "textures/gui/preview.png");

    // layout: sizing
    static Element<?> sizing() {
        return column(
            text("Fixed").width(120),
            text("Half of the parent").widthPercent(50),
            text("Between 80 and 200").minWidth(80).maxWidth(200),
            image(PREVIEW, 16, 9).fillWidth().aspectRatio(16f / 9f)
        ).gap(6);
    }

    // flex: a settings row
    static Flex settingsRow(String title, String description, Element<?> control) {
        return row(
            column(text(title).role(TextRole.BODY_STRONG), caption(description)).gap(2).grow(1),
            control
        ).gap(12);
    }

    // flex: toolbar
    static Flex toolbar() {
        return row(
            iconButton(Icons.ARROW_LEFT).variant(ButtonVariant.GHOST),
            title("Worlds"),
            spacer(),
            searchField().placeholder("Search").width(140),
            button("Create").variant(ButtonVariant.PRIMARY).leadingIcon(Icons.PLUS)
        ).gap(8).align(Align.CENTER);
    }

    // flex: wrapping chips
    static Flex tags(List<String> names) {
        Flex row = row().wrap(true).gap(4).lineGap(4);
        for (String name : names) row.add(chip(name));
        return row;
    }

    // flex: header and scrolling body
    static Flex page(Element<?> content) {
        return column(
            title("Mods"),
            separator(),
            scroll(content).grow(1)
        ).gap(8).fillHeight();
    }

    // flex: distribution
    static Flex footer() {
        return row(button("Back"), button("Next").variant(ButtonVariant.PRIMARY))
            .justify(Justify.SPACE_BETWEEN);
    }

    // grid: form
    static Grid form() {
        return grid(
            text("Name"), textField(),
            text("Seed"), textField().placeholder("Random"),
            text("Notes"), textField().placeholder("Optional")
        ).columns(Track.auto(), Track.flex(1)).gap(6, 10).alignItems(Align.CENTER);
    }

    // grid: dashboard tiles
    static Grid tiles() {
        return grid(
            card(heading("Frame time"), lineChart(Series.of(4, 6, 5, 7))).span(2, 1),
            card(heading("Memory"), progress(0.42f)),
            card(heading("Entities"), text("1 204").role(TextRole.HEADLINE)),
            card(heading("Chunks"), text("625").role(TextRole.HEADLINE)),
            card(heading("Ticks"), text("20.0").role(TextRole.HEADLINE))
        ).columns(Track.flex(1), Track.flex(1), Track.flex(1)).gap(8);
    }

    // grid: responsive
    static Grid gallery(List<Element<?>> cards) {
        Grid grid = grid().responsiveColumns(140).gap(8);
        grid.addAll(cards);
        return grid;
    }

    // absolute: anchors
    static Stack preview() {
        return stack(
            image(PREVIEW, 160, 90),
            badge("Live").tone(Tone.SUCCESS).anchor(Anchor.TOP_LEFT).margin(6),
            iconButton(Icons.MORE).variant(ButtonVariant.GHOST).anchor(Anchor.TOP_RIGHT).margin(4),
            caption("1920 × 1080").anchor(Anchor.BOTTOM_RIGHT).margin(6)
        );
    }

    // absolute: offsets
    static Stack overlay(Element<?> content) {
        return stack(
            content,
            well().inset(8).opacity(0.5f),
            spinner().left(12).bottom(12)
        );
    }

    // layout: scrolling
    static ScrollView longList(List<String> lines) {
        Flex column = column().gap(4);
        for (String line : lines) column.add(text(line));
        ScrollView view = scroll(column);
        view.height(160);
        return view;
    }
}
