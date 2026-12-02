package dev.wiktorfila.filamcui.style;

import dev.wiktorfila.filamcui.animation.Easing;
import dev.wiktorfila.filamcui.animation.MotionSpec;
import dev.wiktorfila.filamcui.render.Material;
import java.util.List;

/**
 * The built-in themes. Each is a different identity rather than a recoloring:
 *
 * <ul>
 *   <li>{@link #FILA}, the default: FilaScope's dark frosted glass, Inter, hairlines and an ice-blue accent.</li>
 *   <li>{@link #GRAPHITE}: opaque, flat and minimal. Neutral greys, a near-white accent, crisp small radii, compact
 *   spacing and snappier motion. For tools that should disappear behind their content.</li>
 *   <li>{@link #PAPER}: a light theme of warm, opaque paper surfaces with soft shadows and an ink-blue accent.</li>
 *   <li>{@link #CRAFT}: expressive and unmistakably Minecraft. The game's own pixel font, square stone-like
 *   controls with bevelled light and hard shadows, vanilla-sized buttons and emerald accents.</li>
 * </ul>
 *
 * <p>All four use the same components. Only tokens and a few slot edits differ.
 */
public final class Themes {
    private Themes() {}

    public static final Theme FILA = Theme.builder()
        .name("Fila")
        .dark(true)
        .colors(ColorScheme.builder()
            .backdrop(0xA305070C)
            .surface(0xA8262E3D, 0xC70F131B)
            .raised(0x1FFFFFFF, 0x0FFFFFFF)
            .sunken(0x24000000)
            .overlay(0xF2262D3A)
            .text(0xFFF3F6FA, 0xB3E4ECF5, 0x75D5E0EC, 0x40D5E0EC)
            .lines(0x1CFFFFFF, 0x29FFFFFF, 0x52FFFFFF)
            .accent(0xFF6DA7EC)
            .accentStrong(0xE65A9BE6)
            .onAccent(0xFFFFFFFF)
            .status(0xFF6FD3A6, 0xFFF5B23D, 0xFFF0604F)
            .shadow(0x8C02040A)
            .build())
        .typography(Typography.inter(1))
        .spacing(Spacing.DEFAULT)
        .shape(Shape.SOFT)
        .sizes(Sizes.DEFAULT)
        .surfaces(Surfaces.GLASS)
        .motion(MotionTokens.DEFAULT)
        .build();

    public static final Theme GRAPHITE = Theme.builder()
        .name("Graphite")
        .dark(true)
        .colors(ColorScheme.builder()
            .backdrop(0xC80A0B0D)
            .surface(0xFF18191C, 0xFF151619)
            .raised(0xFF26272B, 0xFF222327)
            .sunken(0xFF111214)
            .overlay(0xFF1E1F23)
            .text(0xFFECECEE, 0xFFA4A4AB, 0xFF717178, 0xFF48484E)
            .lines(0xFF27282C, 0xFF34353A, 0xFF3D3E44)
            .accent(0xFFE6E6EA)
            .accentStrong(0xFFD2D2D8)
            .status(0xFF57C99A, 0xFFE0A84A, 0xFFE46A5C)
            .shadow(0x99000000)
            .build())
        .typography(Typography.inter(1))
        .spacing(Spacing.COMPACT)
        .shape(Shape.CRISP)
        .sizes(Sizes.DEFAULT)
        .surfaces(new Surfaces(Surfaces.Treatment.SOLID, 0, 0, 0, 0,
            new Material.Shadow(2, 0, 1, 0x4D000000),
            new Material.Shadow(8, 0, 3, 0x80000000),
            new Material.Shadow(16, 0, 6, 0x99000000)))
        .motion(MotionTokens.SNAPPY)
        // Flat controls: no gradient on the primary button, and the selection indicator is a plain fill.
        .style(Slots.BUTTON_PRIMARY, s -> s.background(0xFFE6E6EA).noShadow().light(0)
            .hovered(h -> h.background(0xFFFFFFFF))
            .pressed(p -> p.background(0xFFC8C8CE)))
        .style(Slots.SEGMENTED_INDICATOR, s -> s.background(0xFF34353A).noShadow().light(0).grain(0).borderColor(0xFF44454B))
        .style(Slots.TABS_INDICATOR, s -> s.background(0xFF34353A).noShadow().light(0).grain(0).borderColor(0xFF44454B))
        .style(Slots.NAV_INDICATOR, s -> s.background(0xFF2C2D32).noShadow().light(0).grain(0).borderColor(0xFF3A3B41))
        .build();

    public static final Theme PAPER = Theme.builder()
        .name("Paper")
        .dark(false)
        .colors(ColorScheme.builder()
            .backdrop(0x80141820)
            .surface(0xFFF8F6F1, 0xFFF0EDE6)
            .raised(0xFFFFFFFF, 0xFFF7F5F0)
            .sunken(0x0F2A2418)
            .overlay(0xFFFFFFFF)
            .text(0xFF1D1F23, 0xB31D1F23, 0x801D1F23, 0x4D1D1F23)
            .lines(0x162A2418, 0x2B2A2418, 0x382A2418)
            .accent(0xFF2E6BD6)
            .status(0xFF1C9467, 0xFFB8720A, 0xFFCC3D2C)
            .shadow(0x3D1A1408)
            .build())
        .typography(Typography.inter(1))
        .spacing(Spacing.DEFAULT)
        .shape(new Shape(3, 6, 8, 12, true, 0.5f))
        .sizes(Sizes.DEFAULT)
        .surfaces(new Surfaces(Surfaces.Treatment.SOLID, 0, 0.08f, 0.5f, 0.35f,
            new Material.Shadow(3, 0, 1, 0x241A1408),
            new Material.Shadow(10, 0, 4, 0x331A1408),
            new Material.Shadow(24, 0, 10, 0x4D1A1408)))
        .motion(MotionTokens.DEFAULT)
        // On paper, the thumb needs a visible edge against the light track.
        .style(Slots.SWITCH_THUMB, s -> s.border(0.5f, 0x2E000000))
        .style(Slots.SLIDER_THUMB, s -> s.border(0.5f, 0x2E000000))
        .build();

    public static final Theme CRAFT = Theme.builder()
        .name("Craft")
        .dark(true)
        .colors(ColorScheme.builder()
            .backdrop(0xB0000000)
            .surface(0xFF3A393E, 0xFF2C2B30)
            .raised(0xFF77777A, 0xFF59595C)
            .sunken(0xFF1C1B1F)
            .overlay(0xF0100010)
            .text(0xFFFFFFFF, 0xFFD0D0D0, 0xFFA0A0A0, 0xFF6A6A6A)
            .lines(0xFF242327, 0xFF000000, 0xFF000000)
            .accent(0xFF4FC064)
            .accentStrong(0xFF3A9A4D)
            .onAccent(0xFFFFFFFF)
            .status(0xFF55FF55, 0xFFFFAA00, 0xFFFF5555)
            .shadow(0xC0000000)
            .build())
        .typography(Typography.minecraft())
        .spacing(new Spacing(2, 4, 6, 8, 10, 14, 20))
        .shape(Shape.SQUARE)
        .sizes(Sizes.VANILLA)
        // Hard, offset shadows and strong key light give square controls a bevelled, block-like look.
        .surfaces(new Surfaces(Surfaces.Treatment.SOLID, 0, 0.3f, 0.9f, 0.95f,
            new Material.Shadow(0.6f, 1, 1, 0x99000000),
            new Material.Shadow(0.6f, 2, 2, 0xA6000000),
            new Material.Shadow(0.6f, 3, 3, 0xB3000000)))
        .motion(new MotionTokens(MotionSpec.spring(9, 1), MotionSpec.spring(5, 0.9), MotionSpec.spring(3, 1),
            MotionSpec.spring(2, 1), MotionSpec.tween(0.12, Easing.STANDARD), MotionSpec.tween(0.22, Easing.EASE_OUT), 4, 1))
        .interactionSounds(true)
        // Vanilla-like buttons: stone faces, black outlines, a pale rim on hover.
        .style(Slots.BUTTON_SECONDARY, s -> s.background(0xFF7A7A7D, 0xFF545457, 90).border(1, 0xFF000000)
            .hovered(h -> h.background(0xFF8A8FB0, 0xFF5E6386, 90).borderColor(0xFFFFFFFF))
            .pressed(p -> p.background(0xFF5A5A5D, 0xFF46464A, 90))
            .focused(f -> f.borderColor(0xFFFFFFFF)))
        .style(Slots.BUTTON_PRIMARY, s -> s.border(1, 0xFF000000).hovered(h -> h.borderColor(0xFFFFFFFF))
            .focused(f -> f.borderColor(0xFFFFFFFF)))
        // Vanilla tooltip colors: near-black violet with a purple rim.
        .style(Slots.TOOLTIP, s -> s.background(0xF0100010).border(1, 0x805000FF).light(0).grain(0))
        .style(Slots.POPOVER, s -> s.background(0xF0100010).border(1, 0x805000FF).light(0).grain(0))
        .style(Slots.TEXT_FIELD, s -> s.background(0xFF000000).border(1, 0xFFA0A0A0)
            .focused(f -> f.borderColor(0xFFFFFFFF)))
        .style(Slots.SWITCH_THUMB, s -> s.background(0xFFC6C6C6, 0xFF8B8B8B, 90).border(1, 0xFF000000).light(0.9f))
        .style(Slots.SLIDER_THUMB, s -> s.background(0xFFC6C6C6, 0xFF8B8B8B, 90).border(1, 0xFF000000).light(0.9f))
        .build();

    /** The default theme. */
    public static Theme defaultTheme() {
        return FILA;
    }

    /** Every built-in theme, for pickers. */
    public static List<Theme> all() {
        return List.of(FILA, GRAPHITE, PAPER, CRAFT);
    }
}
