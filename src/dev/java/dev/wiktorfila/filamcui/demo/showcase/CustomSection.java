package dev.wiktorfila.filamcui.demo.showcase;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.ButtonVariant;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.state.State;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.ui.Element;

/** A component written from scratch, and per-instance style overrides of built-in ones. */
final class CustomSection {
    private CustomSection() {}

    static Element<?> build() {
        State<String> readout = State.of("40% · 40% · 40%");
        float[] values = {0.4f, 0.4f, 0.4f};
        Runnable update = () -> readout.set(Math.round(values[0] * 100) + "% · " + Math.round(values[1] * 100) + "% · "
            + Math.round(values[2] * 100) + "%");
        var gauges = row(
            new Gauge("VOLUME").onChange(value -> { values[0] = value; update.run(); }),
            new Gauge("MUSIC").onChange(value -> { values[1] = value; update.run(); }),
            new Gauge("AMBIENT").onChange(value -> { values[2] = value; update.run(); }),
            column(text(readout).role(TextRole.BODY_STRONG),
                caption("Drag a dial, or focus one with Tab and use the arrow keys. Gauge.java is about 150 lines: "
                    + "measuring, painting, pointer and keyboard input, and an animated needle.")).gap(3).shrink(1)
        ).gap(10).align(Align.CENTER);

        var overrides = row(
            button("Rounded").style(s -> s.radius(2)),
            button("Custom accent").variant(ButtonVariant.PRIMARY)
                .style(s -> s.background(0xFF4CC38A, 0xFF2F9A66, 90).borderColor(0xB3A6F5CF)
                    .hovered(h -> h.background(0xFF5FD69C, 0xFF38AC74, 90))),
            button("Outlined amber").variant(ButtonVariant.OUTLINED)
                .style(s -> s.borderColor(0xFFF5B23D).foreground(0xFFF5B23D).hovered(h -> h.background(0x26F5B23D))),
            button("Big press").style(s -> s.pressed(p -> p.scale(0.9f)))
        ).gap(6).wrap(true).lineGap(6);

        var slotted = row(
            column(text("Any element").role(TextRole.BODY_STRONG), caption("styled as a card")).gap(2).styleSlot(Slots.CARD).padding(8),
            column(text("Or a well").role(TextRole.BODY_STRONG), caption("with one call")).gap(2).styleSlot(Slots.WELL).padding(8),
            column(text("Or the HUD glass").role(TextRole.BODY_STRONG), caption("used for overlays")).gap(2).styleSlot(Slots.HUD)
        ).gap(8);

        return Blocks.page("Custom components", "Extend Element to make your own; restyle any instance without forking.",
            Blocks.group("A component from scratch", null, gauges),
            Blocks.group("Per-instance styles", "Set only what changes. State layers animate like the defaults.", overrides),
            Blocks.group("Theme slots on any element", null, slotted));
    }
}
