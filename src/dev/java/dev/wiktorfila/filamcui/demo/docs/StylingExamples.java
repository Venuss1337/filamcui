package dev.wiktorfila.filamcui.demo.docs;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.Button;
import dev.wiktorfila.filamcui.components.ButtonVariant;
import dev.wiktorfila.filamcui.components.Flex;
import dev.wiktorfila.filamcui.render.Material;
import dev.wiktorfila.filamcui.style.ColorScheme;
import dev.wiktorfila.filamcui.style.Shape;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.StyleSet;
import dev.wiktorfila.filamcui.style.Surfaces;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.style.Themes;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Typography;
import dev.wiktorfila.filamcui.text.FontFamily;
import dev.wiktorfila.filamcui.text.FontWeight;
import dev.wiktorfila.filamcui.text.Typeface;
import dev.wiktorfila.filamcui.ui.Element;
import net.minecraft.resources.Identifier;

/** docs/styling.md, docs/themes.md, docs/typography.md and docs/materials.md */
final class StylingExamples {
    private StylingExamples() {}

    // styling: variants
    static Flex actions() {
        return row(
            button("Save").variant(ButtonVariant.PRIMARY),
            button("Cancel"),
            button("Delete world").variant(ButtonVariant.DANGER)
        ).gap(6);
    }

    // styling: instance override
    static Button warningButton() {
        return button("Reset everything").style(style -> style
            .border(1, 0xFFF5B23D)
            .foreground(0xFFF5B23D)
            .hovered(hover -> hover.background(0x33F5B23D)));
    }

    // styling: own slot
    static final Slot QUEST_CARD = Slot.of("yourmod:quest_card", theme -> StyleSet.builder()
        .background(theme.colors().raised(), theme.colors().raisedEnd(), 90)
        .border(0.5f, theme.colors().border())
        .radius(theme.shape().large())
        .padding(10)
        .hovered(hover -> hover.border(0.5f, theme.colors().borderStrong()))
        .selected(selected -> selected.border(1, theme.colors().accent()))
        .build());

    static Flex questCard(String title, String detail) {
        return column(heading(title), caption(detail)).gap(3).styleSlot(QUEST_CARD);
    }

    // themes: derive
    static final Theme EMERALD = Themes.FILA.toBuilder()
        .name("Emerald")
        .accent(0xFF3FCF8E)
        .build();

    // themes: build
    static final Theme TERMINAL = Theme.builder()
        .name("Terminal")
        .dark(true)
        .colors(ColorScheme.builder()
            .backdrop(0xD0000000)
            .surface(0xFF050805, 0xFF050805)
            .raised(0xFF0C140C, 0xFF0C140C)
            .sunken(0xFF020302)
            .overlay(0xFF0A100A)
            .text(0xFFB6F7B0, 0xFF7BC775, 0xFF4E8A4A, 0xFF2D4F2B)
            .lines(0xFF143014, 0xFF1E4A1E, 0xFF2E6B2E)
            .accent(0xFF5CFF5C)
            .status(0xFF5CFF5C, 0xFFE8E85C, 0xFFFF5C5C)
            .shadow(0x00000000)
            .build())
        .typography(Typography.minecraft())
        .shape(Shape.SQUARE)
        .treatment(Surfaces.Treatment.SOLID)
        .style(Slots.BUTTON_PRIMARY, style -> style.foreground(0xFF000000))
        .build();

    // themes: subtree
    static Element<?> previewCard() {
        return card(heading("Light preview"), text("This card uses the Paper theme inside a dark screen."))
            .theme(Themes.PAPER);
    }

    // typography: own fonts
    static Typography customTypography() {
        FontFamily family = FontFamily.builder()
            .weight(FontWeight.REGULAR, new Typeface(Identifier.fromNamespaceAndPath("yourmod", "font/body_regular.ttf")))
            .weight(FontWeight.SEMIBOLD, new Typeface(Identifier.fromNamespaceAndPath("yourmod", "font/body_semibold.ttf")))
            .build();
        return Typography.inter(1).toBuilder()
            .role(TextRole.BODY, family.style(FontWeight.REGULAR, 6.5f))
            .role(TextRole.TITLE, family.style(FontWeight.SEMIBOLD, 9.5f))
            .build();
    }

    // materials: direct
    static final Material TINTED_GLASS = new Material(
        new Material.Gradient(0x99203040, 0xCC101820, 112), 1, 0.9f, 0.2f,
        new Material.Border(0.5f, 0x40FFFFFF), new Material.Shadow(18, 0, 6, 0x80000000), 0.8f);
}
