package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.FlexLayout;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.ui.Icons;
import dev.wiktorfila.filamcui.ui.KeyPress;
import dev.wiktorfila.filamcui.ui.ScrollEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * A number typed or stepped: a text field with minus and plus buttons.
 *
 * <pre>{@code
 * Ui.numberField(1, 64).step(1).bind(stackSize)
 * Ui.numberField(0, 1).step(0.05).decimals(2).bind(opacity)
 * }</pre>
 *
 * <ul>
 *   <li>Typing accepts digits, one decimal point and a leading minus. The value updates as soon as the text is a
 *   number in range; otherwise the field shows the error state and keeps the last valid value.</li>
 *   <li>Up and Down, the buttons, and the wheel while focused step by {@link #step}, clamped to the range.</li>
 *   <li>Leaving the field rewrites the text in the canonical format.</li>
 * </ul>
 */
public final class NumberField extends ValueControl<Double, NumberField> {
    private final FlexLayout row = new FlexLayout(Axis.HORIZONTAL);
    private final TextField field = new TextField();
    private final double min;
    private final double max;
    private double step = 1;
    private int decimals = 0;

    public NumberField(double min, double max) {
        super(min);
        if (!(max >= min)) throw new IllegalArgumentException("The maximum must not be below the minimum");
        this.min = min;
        this.max = max;
        row.setGap(3);
        row.setAlignItems(Align.CENTER);
        field.filter(codepoint -> Character.isDigit(codepoint) || codepoint == '.' || codepoint == '-');
        field.validate(this::check);
        field.grow(1).width(40);
        field.onChange(this::typed);
        field.onKeyPress(this::stepKeys);
        addChild(Button.icon(Icons.MINUS).variant(ButtonVariant.GHOST).label("Decrease").onClick(() -> stepBy(-1)));
        addChild(field);
        addChild(Button.icon(Icons.PLUS).variant(ButtonVariant.GHOST).label("Increase").onClick(() -> stepBy(1)));
    }

    public NumberField step(double size) {
        if (!(size > 0)) throw new IllegalArgumentException("Step must be positive");
        step = size;
        return this;
    }

    /** Digits after the decimal point in the displayed text. */
    public NumberField decimals(int count) {
        if (count < 0 || count > 8) throw new IllegalArgumentException("Between 0 and 8 decimals");
        decimals = count;
        return this;
    }

    @Override
    protected boolean defaultFocusable() {
        return false;
    }

    private String format(double value) {
        return BigDecimal.valueOf(value).setScale(decimals, RoundingMode.HALF_UP).toPlainString();
    }

    private String check(String text) {
        if (text.isEmpty() || text.equals("-")) return "Enter a number";
        try {
            double value = Double.parseDouble(text);
            if (value < min || value > max) return "Between " + format(min) + " and " + format(max);
            return null;
        } catch (NumberFormatException invalid) {
            return "Enter a number";
        }
    }

    private void typed(String text) {
        if (check(text) == null) commit(Double.parseDouble(text));
    }

    private void stepBy(int direction) {
        double current = value() == null ? min : value();
        double next = Math.clamp(Math.round((current + direction * step) / step) * step, min, max);
        commit(next);
        field.value(format(next));
    }

    private boolean stepKeys(KeyPress key) {
        if (key.isUp() || key.isDown()) {
            stepBy(key.isUp() ? 1 : -1);
            return true;
        }
        return false;
    }

    @Override
    protected boolean onScroll(ScrollEvent event) {
        if (!field.isFocused() || event.deltaY() == 0) return false;
        stepBy(event.deltaY() > 0 ? 1 : -1);
        return true;
    }

    @Override
    protected void valueShown(Double value, boolean first) {
        // Rewrite the text only when it does not already say this number, so typing "1." is not interrupted.
        String text = field.value();
        boolean matches = false;
        try {
            matches = text != null && !text.isEmpty() && Double.parseDouble(text) == (value == null ? min : value);
        } catch (NumberFormatException ignored) {
            // Not a number yet: the player is typing.
        }
        if (!matches && !field.isFocused()) field.value(format(value == null ? min : value));
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        // Once the player leaves the field, show the value in its canonical format, for example "5" for "05".
        if (!field.isFocused()) {
            String canonical = format(value() == null ? min : value());
            if (!canonical.equals(field.value())) field.value(canonical);
        }
    }

    /** The text field, for a {@link FormField} or styling. */
    public TextField field() {
        return field;
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return row.measure(children(), constraints);
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        row.arrange(children(), x, y, width, height);
    }
}
