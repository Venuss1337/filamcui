package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.state.Observable;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icon;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Short factory methods for every built-in component. Import them statically and an interface reads like its
 * structure:
 *
 * <pre>{@code
 * import static dev.wiktorfila.filamcui.components.Ui.*;
 *
 * column(
 *     heading("Settings"),
 *     row(text("Enable notifications"), spacer(), toggle().bind(settings.notifications())),
 *     button("Save").variant(ButtonVariant.PRIMARY).onClick(settings::save)
 * ).padding(24).gap(12);
 * }</pre>
 *
 * <p>Each method returns the component's own type, so its specific options follow in the chain. Every component
 * can also be constructed directly with {@code new}.
 */
public final class Ui {
    private Ui() {}

    // Layout containers

    /** Children side by side, centred vertically. */
    public static Flex row(Element<?>... children) {
        return new Flex(Axis.HORIZONTAL).add(children);
    }

    /** Children stacked top to bottom, stretched to the column's width. */
    public static Flex column(Element<?>... children) {
        return new Flex(Axis.VERTICAL).add(children);
    }

    public static Grid grid(Element<?>... children) {
        return new Grid().add(children);
    }

    /** Children layered in the same space. */
    public static Stack stack(Element<?>... children) {
        return new Stack().add(children);
    }

    /** A column on the theme's panel material: FilaScope's glass slab by default. */
    public static Flex panel(Element<?>... children) {
        return column(children).styleSlot(Slots.PANEL);
    }

    /** A column on a lighter grouping surface. Use sparingly; space and separators group most content. */
    public static Flex card(Element<?>... children) {
        return column(children).styleSlot(Slots.CARD);
    }

    /** A column in a sunken well, for previews and plots. */
    public static Flex well(Element<?>... children) {
        return column(children).styleSlot(Slots.WELL);
    }

    /** Fills leftover space in a row or column. */
    public static Spacer spacer() {
        return new Spacer(0).grow(1);
    }

    /** A fixed gap. */
    public static Spacer spacer(float units) {
        return new Spacer(units);
    }

    /** A horizontal hairline. */
    public static Separator separator() {
        return new Separator(Axis.HORIZONTAL);
    }

    /** A vertical hairline, for rows. */
    public static Separator verticalSeparator() {
        return new Separator(Axis.VERTICAL);
    }

    /** Scrolls its content vertically when it is taller than the space given. */
    public static ScrollView scroll(Element<?> content) {
        return new ScrollView(content);
    }

    // Text

    public static Text text(String text) {
        return new Text(text);
    }

    /** Text that follows a getter, checked once per frame. Same-width changes repaint without layout. */
    public static Text text(Supplier<? extends CharSequence> source) {
        return new Text(source);
    }

    public static Text text(Observable<?> source) {
        return new Text(source);
    }

    public static Text title(String text) {
        return new Text(text).role(TextRole.TITLE);
    }

    public static Text heading(String text) {
        return new Text(text).role(TextRole.HEADING);
    }

    /** A small spaced-capitals group label, such as "AUDIO". */
    public static Text label(String text) {
        return new Text(text).role(TextRole.LABEL).tertiary();
    }

    /** Secondary small text for descriptions and hints. */
    public static Text caption(String text) {
        return new Text(text).role(TextRole.CAPTION).tertiary();
    }

    public static IconView icon(Icon icon) {
        return new IconView(icon);
    }

    // Controls

    public static Button button(String text) {
        return new Button(text);
    }

    public static Button iconButton(Icon icon) {
        return Button.icon(icon);
    }

    public static Toggle toggle() {
        return new Toggle();
    }

    public static Checkbox checkbox(String label) {
        return new Checkbox(label);
    }

    public static <T> RadioGroup<T> radioGroup(List<T> options, Function<? super T, String> labels) {
        return new RadioGroup<>(options, labels);
    }
}
