package dev.wiktorfila.filamcui.demo.showcase;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.ButtonVariant;
import dev.wiktorfila.filamcui.components.SampleBuffer;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icon;
import dev.wiktorfila.filamcui.ui.Icons;
import net.minecraft.client.Minecraft;

/** The first page: what FilaMCUI is, a live reading, and the way into each area. */
final class OverviewSection {
    private OverviewSection() {}

    static Element<?> build(ShowcaseScreen screen) {
        // Minecraft updates its frame rate once a second. The watch records each new reading for the sparkline;
        // the text getter itself only reads, as live getters must.
        SampleBuffer fps = new SampleBuffer(60);
        var liveFps = text(() -> String.valueOf(Minecraft.getInstance().getFps())).role(TextRole.DISPLAY)
            .watch(() -> Minecraft.getInstance().getFps(), value -> fps.add(value));

        var hero = row(
            column(
                label("NATIVE MINECRAFT INTERFACES"),
                text("Layout, components, themes and motion, drawn with Minecraft's own renderer.")
                    .role(TextRole.HEADLINE).maxWidth(250),
                caption("Every element on this page is built with the public API: rows, columns, grids, styled "
                    + "components and springs. No browser, no web view.").maxWidth(260),
                row(button("Explore components").variant(ButtonVariant.PRIMARY).trailingIcon(Icons.ARROW_RIGHT)
                        .onClick(() -> screen.showSection(ShowcaseScreen.Section.CONTROLS)),
                    button("Example apps").variant(ButtonVariant.GHOST)
                        .onClick(() -> screen.showSection(ShowcaseScreen.Section.EXAMPLES))).gap(6).margin(4, 0, 0, 0)
            ).gap(6).grow(1).shrink(1),
            column(label("FRAMES PER SECOND"), liveFps, caption("Measured now, in this game"),
                sparkline(fps).size(96, 18).margin(4, 0, 0, 0)).gap(2).align(Align.END)
        ).gap(16).align(Align.START);

        var areas = grid(
            area(Icons.GRID, "Layout", "Flexbox rows and columns, grids, stacks and absolute anchors."),
            area(Icons.PALETTE, "Themes", "Semantic tokens, state-aware styles and four built-in identities."),
            area(Icons.PLAY, "Motion", "Interruptible springs, tweens and keyframes. Reduced motion built in."),
            area(Icons.CHART, "Data", "Virtualized lists, sortable tables, trees and live charts."),
            area(Icons.COPY, "Overlays", "Menus, popovers, dialogs, toasts and tooltips with focus handling."),
            area(Icons.CUBE, "Minecraft", "Items, player heads, key bindings and opt-in menu replacement.")
        ).responsiveColumns(120).gap(14, 14);

        return Blocks.page("Overview", "A tour of FilaMCUI 2.0. Pick a section on the left.",
            hero,
            Blocks.group("What is inside", null, areas));
    }

    private static Element<?> area(Icon icon, String title, String description) {
        return row(
            icon(icon).iconSize(9).secondary().margin(1, 0, 0, 0),
            column(text(title).role(TextRole.BODY_STRONG), caption(description)).gap(2).shrink(1).grow(1)
        ).gap(7).align(Align.START);
    }
}
