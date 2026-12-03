package dev.wiktorfila.filamcui.demo.showcase;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.ButtonVariant;
import dev.wiktorfila.filamcui.components.RangeSlider;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.state.State;
import dev.wiktorfila.filamcui.style.ControlSize;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icons;
import java.util.List;

/** Buttons, switches, checkboxes, radios, sliders, segments, chips and selects. */
final class ControlsSection {
    private ControlsSection() {}

    enum Quality { FROSTED, CLEAR, SOLID }

    static Element<?> build() {
        var variants = row(
            button("Primary").variant(ButtonVariant.PRIMARY),
            button("Secondary"),
            button("Tinted").variant(ButtonVariant.TINTED),
            button("Outlined").variant(ButtonVariant.OUTLINED),
            button("Ghost").variant(ButtonVariant.GHOST),
            button("Delete").variant(ButtonVariant.DANGER).leadingIcon(Icons.TRASH)
        ).gap(6).wrap(true).lineGap(6);

        var sizes = row(
            button("Small").size(ControlSize.SMALL),
            button("Medium"),
            button("Large").size(ControlSize.LARGE).variant(ButtonVariant.PRIMARY).trailingIcon(Icons.ARROW_RIGHT),
            iconButton(Icons.SEARCH).tooltip("Search"),
            iconButton(Icons.EDIT).variant(ButtonVariant.OUTLINED).tooltip("Rename"),
            iconButton(Icons.MORE).variant(ButtonVariant.GHOST).tooltip("More actions"),
            button("Disabled").disabled(true)
        ).gap(6).wrap(true).lineGap(6).align(Align.CENTER);

        State<Boolean> pinned = State.of(true);
        var toggles = column(
            Blocks.setting("Show coordinates", "Draws your position in the corner of the HUD", toggle().value(true)),
            Blocks.setting("Pause on lost focus", "Opens the pause menu when the window loses focus", toggle()),
            Blocks.setting("Hardware cursor", "Unavailable on this platform", toggle().disabled(true)),
            row(checkbox("Remember me"), checkbox("Partly selected").indeterminate(true), checkbox("Disabled").disabled(true),
                button("Pinned").leadingIcon(Icons.STAR).toggles(pinned)).gap(12).wrap(true)
        ).gap(10);

        var choices = column(
            radioGroup(List.of("Peaceful", "Easy", "Normal", "Hard"), value -> value).horizontal().value("Normal"),
            segmented(List.of(Quality.values()), quality -> switch (quality) {
                case FROSTED -> "Frosted";
                case CLEAR -> "Clear";
                case SOLID -> "Solid";
            }).width(220),
            row(chip("Graph").value(true), chip("Frame time").value(true), chip("Tick"), chip("Memory")).gap(5).wrap(true),
            select(List.of("English (UK)", "Deutsch", "Español", "Polski", "日本語"), value -> value)
                .value("English (UK)").width(140)
        ).gap(10).align(Align.START);

        State<Float> volume = State.of(70f);
        var sliders = column(
            row(icon(Icons.BELL).secondary(), slider(0, 100).bind(volume).format(value -> Math.round(value) + "%").grow(1)).gap(8),
            row(caption("Render distance"), spacer(), slider(2, 32).step(2).value(12f).format(value -> Math.round(value) + " chunks").width(190)).gap(8),
            row(caption("Level range"), spacer(), new RangeSlider(1, 100).value(new RangeSlider.Range(20, 65)).width(190)).gap(8)
        ).gap(10);

        return Blocks.page("Controls", "Every control has the same states: hover, press, keyboard focus and disabled.",
            Blocks.group("Button variants", "One primary action per view; ghost buttons for toolbars.", variants),
            Blocks.group("Sizes and icons", null, sizes),
            Blocks.group("Switches and checkboxes", null, toggles),
            Blocks.group("Choices", "Radios, a segmented control, filter chips and a select.", choices),
            Blocks.group("Sliders", "Drag, click the track, or use the arrow keys while focused.", sliders));
    }
}
