package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.FlexLayout;
import dev.wiktorfila.filamcui.layout.Justify;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.state.State;
import dev.wiktorfila.filamcui.style.ControlSize;
import dev.wiktorfila.filamcui.style.InteractionState;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.ui.Icon;
import java.util.Objects;

/**
 * A button: a label, optional icons, and an action.
 *
 * <pre>{@code
 * Ui.button("Save").variant(ButtonVariant.PRIMARY).onClick(settings::save)
 * Ui.button("Delete world").variant(ButtonVariant.DANGER).leadingIcon(Icons.TRASH)
 * Ui.iconButton(Icons.SETTINGS).tooltip("Settings")
 * }</pre>
 *
 * <ul>
 *   <li><b>Variants</b> choose the theme slot: see {@link ButtonVariant}.</li>
 *   <li><b>Sizes</b>: {@link ControlSize}, whose heights come from the theme.</li>
 *   <li><b>States</b>: hover brightens, press dims and shrinks slightly, keyboard focus draws the accent rim,
 *   disabled fades. All transitions animate on the theme's quick spring.</li>
 *   <li><b>Toggle buttons</b>: {@link #checked(boolean)} shows the checked state, for example a selected tool.</li>
 * </ul>
 *
 * <p>Buttons activate on click or on Enter or Space while focused, and do not shrink below their content in rows.
 */
public final class Button extends Container<Button> {
    private final FlexLayout row = new FlexLayout(Axis.HORIZONTAL);
    private ButtonVariant variant = ButtonVariant.SECONDARY;
    private ControlSize size = ControlSize.MEDIUM;
    private Text label;
    private IconView leading;
    private IconView trailing;
    private boolean iconOnly;
    // Set once the button has been used as a toggle, so it is announced as one.
    private boolean toggleButton;

    public Button(String text) {
        row.setJustify(Justify.CENTER);
        row.setAlignItems(Align.CENTER);
        row.setGap(4);
        shrink(0);
        if (text != null && !text.isEmpty()) {
            label = new Text(text).singleLine();
            addChild(label);
        }
    }

    /** A square button showing only an icon. Give it a {@link #tooltip} or {@link #label} so it can be named. */
    public static Button icon(Icon icon) {
        Button button = new Button(null);
        button.iconOnly = true;
        // Square buttons centre their icon; the style's horizontal padding would make them wide.
        button.padding(0);
        button.leading = new IconView(icon);
        button.addChild(button.leading);
        return button;
    }

    @Override
    protected Slot defaultSlot() {
        return ButtonVariant.SECONDARY.slot();
    }

    @Override
    protected boolean defaultFocusable() {
        return true;
    }

    public Button variant(ButtonVariant value) {
        variant = Objects.requireNonNull(value);
        styleSlot(value.slot());
        return this;
    }

    public ButtonVariant variant() {
        return variant;
    }

    public Button size(ControlSize value) {
        size = Objects.requireNonNull(value);
        markLayoutDirty();
        return this;
    }

    public Button text(String text) {
        if (label == null) {
            label = new Text(text).singleLine();
            insertChild(leading != null ? 1 : 0, label);
        } else {
            label.text(text);
        }
        return this;
    }

    public Button leadingIcon(Icon icon) {
        if (leading == null) {
            leading = new IconView(icon);
            insertChild(0, leading);
        } else {
            leading.icon(icon);
        }
        return this;
    }

    public Button trailingIcon(Icon icon) {
        if (trailing == null) {
            trailing = new IconView(icon);
            addChild(trailing);
        } else {
            trailing.icon(icon);
        }
        return this;
    }

    /** Shows the checked state, for toggle buttons and selected tools. */
    public Button checked(boolean value) {
        toggleButton = true;
        setState(InteractionState.CHECKED, value);
        setState(InteractionState.SELECTED, value);
        return this;
    }

    /**
     * Makes this a toggle button for a state: it shows as checked while the state is true, and clicking flips the
     * state. Use it for tools and view options, such as "Pin" or "Show grid".
     */
    public Button toggles(State<Boolean> state) {
        Objects.requireNonNull(state);
        watch(state, value -> checked(Boolean.TRUE.equals(value)));
        return onClick(() -> state.update(value -> !Boolean.TRUE.equals(value)));
    }

    @Override
    protected String narrationRole() {
        return toggleButton ? "toggle button" : "button";
    }

    public boolean isChecked() {
        return InteractionState.CHECKED.in(states());
    }

    /** The label element, for styling it directly. */
    public Text label() {
        return label;
    }

    @Override
    protected String defaultLabel() {
        return label != null ? label.text() : null;
    }

    @Override
    protected String narrationValue() {
        return isChecked() ? "selected" : null;
    }

    private float controlHeight() {
        Theme theme = effectiveTheme();
        return theme != null ? theme.sizes().control(size) : 16;
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        var padding = layoutProperties().padding();
        float height = Math.max(0, controlHeight() - padding.vertical());
        if (iconOnly) {
            Size content = row.measure(children(), constraints);
            float side = Math.max(height, content.width());
            return constraints.clamp(side, Math.max(height, content.height()));
        }
        Size content = row.measure(children(), constraints);
        return constraints.clamp(content.width(), Math.max(height, content.height()));
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        row.arrange(children(), x, y, width, height);
    }
}
