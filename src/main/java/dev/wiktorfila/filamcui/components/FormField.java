package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.FlexLayout;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Tone;
import dev.wiktorfila.filamcui.ui.Element;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * A labelled form control: a label above, the control, and a help line below that becomes the error message when
 * there is one. A {@link TextField}'s validation error shows automatically.
 *
 * <pre>{@code
 * Ui.field("Server address", textField().placeholder("play.example.net").validate(Address::check))
 *     .help("Host name or IP address, with an optional port")
 * }</pre>
 */
public final class FormField extends Container<FormField> {
    private final FlexLayout column = new FlexLayout(Axis.VERTICAL);
    private final Text label;
    private final Element<?> control;
    private final Text help = new Text("").role(TextRole.CAPTION).tertiary();
    private String helpText = "";
    private Supplier<String> error;

    public FormField(String label, Element<?> control) {
        this.label = new Text(Objects.requireNonNull(label)).role(TextRole.BODY_STRONG);
        this.control = Objects.requireNonNull(control);
        column.setGap(4);
        addChild(this.label);
        addChild(control);
        addChild(help);
        if (control instanceof TextField field) error = field::error;
        help.visible(false);
        setWantsFrames(true);
        control.label(label);
    }

    /** A hint under the control, shown while there is no error. */
    public FormField help(String text) {
        helpText = text == null ? "" : text;
        return this;
    }

    /** Where the error message comes from, checked each frame. Null or empty means no error. */
    public FormField error(Supplier<String> source) {
        error = source;
        return this;
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        String message = error != null ? error.get() : null;
        boolean failing = message != null && !message.isEmpty();
        String shown = failing ? message : helpText;
        help.text(shown);
        if (failing) help.tone(Tone.DANGER);
        else help.tertiary();
        help.visible(!shown.isEmpty());
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return column.measure(children(), constraints);
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        column.arrange(children(), x, y, width, height);
    }
}
