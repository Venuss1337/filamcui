package dev.wiktorfila.filamcui.style;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import dev.wiktorfila.filamcui.animation.Colors;
import org.junit.jupiter.api.Test;

class StyleTest {
    @Test
    void laterStatesWinAndUnsetPropertiesInherit() {
        StyleSet set = StyleSet.builder()
            .background(1).foreground(10).radius(4)
            .hovered(h -> h.background(2).foreground(20))
            .selected(s -> s.foreground(30))
            .disabled(d -> d.foreground(40))
            .build();
        int hovered = InteractionState.HOVERED.bit();
        int selected = InteractionState.SELECTED.bit();
        int disabled = InteractionState.DISABLED.bit();

        assertEquals(2, set.resolve(hovered).fill().start());
        assertEquals(20, set.resolve(hovered).foreground());
        // Selected comes after hovered, so a hovered selected item keeps its selected color.
        assertEquals(30, set.resolve(hovered | selected).foreground());
        assertEquals(2, set.resolve(hovered | selected).fill().start());
        assertEquals(40, set.resolve(hovered | selected | disabled).foreground());
        assertEquals(4f, set.resolve(hovered | selected | disabled).radius());
        assertSame(set.resolve(hovered), set.resolve(hovered));
    }

    @Test
    void instanceOverridesMergeStateByState() {
        StyleSet theme = StyleSet.builder().background(1).radius(4).hovered(h -> h.background(2)).build();
        StyleSet instance = StyleSet.builder().radius(0).hovered(h -> h.foreground(99)).build();
        StyleSet merged = theme.merge(instance);
        Style hovered = merged.resolve(InteractionState.HOVERED.bit());
        assertEquals(0f, hovered.radius());
        assertEquals(2, hovered.fill().start());
        assertEquals(99, hovered.foreground());
        assertNull(merged.resolve(0).foreground());
    }

    @Test
    void themeEditsComposeInOrderOnTopOfTokenDefaults() {
        Theme edited = Themes.FILA.toBuilder()
            .style(Slots.BUTTON_PRIMARY, s -> s.radius(2))
            .style(Slots.BUTTON_PRIMARY, s -> s.foreground(0xFF000000))
            .build();
        Style primary = edited.style(Slots.BUTTON_PRIMARY).resolve(0);
        assertEquals(2f, primary.radius());
        assertEquals(0xFF000000, primary.foreground());
        // The untouched default still comes from the tokens.
        assertEquals(Themes.FILA.style(Slots.BUTTON_PRIMARY).resolve(0).fill(), primary.fill());
    }

    @Test
    void changingTheAccentRestylesEveryComponentThatUsesIt() {
        Theme green = Themes.FILA.toBuilder().accent(0xFF4CC38A).build();
        int checkedTrack = green.style(Slots.SWITCH_TRACK).resolve(InteractionState.CHECKED.bit()).fill().start();
        int originalTrack = Themes.FILA.style(Slots.SWITCH_TRACK).resolve(InteractionState.CHECKED.bit()).fill().start();
        assertNotEquals(originalTrack, checkedTrack);
        assertEquals(0xFF4CC38A, green.style(Slots.SLIDER_FILL).resolve(0).fill().start());
        assertEquals(0xFF4CC38A, green.colors().accent());
    }

    @Test
    void builtInThemesResolveEverySlotAndKeepReadableText() {
        for (Theme theme : Themes.all()) {
            for (var field : Slots.class.getFields()) {
                try {
                    Slot slot = (Slot) field.get(null);
                    theme.style(slot).resolve(0);
                } catch (IllegalAccessException impossible) {
                    throw new AssertionError(impossible);
                }
            }
            // Primary text must stand out against an opaque version of the panel surface.
            int surface = DefaultStyles.opaque(theme.colors().surfaceEnd());
            double contrast = Colors.contrast(theme.colors().text() | 0xFF000000, surface);
            assertEquals(true, contrast >= 7, theme.name() + " text contrast " + contrast);
        }
    }
}
