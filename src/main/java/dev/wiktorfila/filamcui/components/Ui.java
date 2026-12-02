package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.state.Observable;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Tone;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icon;
import dev.wiktorfila.filamcui.ui.Icons;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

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
 * can also be constructed with {@code new}. Methods are grouped as in the component reference: layout, text and
 * media, controls, navigation, data, feedback, Minecraft, and dynamic content.
 */
public final class Ui {
    private Ui() {}

    // Layout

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

    // Text and media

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

    public static Image image(Identifier texture, float width, float height) {
        return new Image(texture, width, height);
    }

    public static Badge badge(String text) {
        return new Badge(text);
    }

    public static Badge badge(Supplier<? extends CharSequence> text) {
        return new Badge(text);
    }

    public static Avatar avatar(String name) {
        return new Avatar(name);
    }

    public static KeyCap keycap(String key) {
        return new KeyCap(key);
    }

    /** The current key of a Minecraft key binding as a key cap. */
    public static KeyCap keycap(KeyMapping mapping) {
        return KeyCap.of(mapping);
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

    public static Slider slider(float min, float max) {
        return new Slider(min, max);
    }

    public static RangeSlider rangeSlider(float min, float max) {
        return new RangeSlider(min, max);
    }

    public static TextField textField() {
        return new TextField();
    }

    /** A text field with a search icon, placeholder and clear button. */
    public static TextField searchField() {
        return new TextField().leadingIcon(Icons.SEARCH).placeholder("Search").clearButton(true);
    }

    public static NumberField numberField(double min, double max) {
        return new NumberField(min, max);
    }

    public static <T> Select<T> select(List<T> options, Function<? super T, String> labels) {
        return new Select<>(options, labels);
    }

    public static ComboBox comboBox(List<String> suggestions) {
        return new ComboBox(suggestions);
    }

    public static <T> SegmentedControl<T> segmented(List<T> options, Function<? super T, String> labels) {
        return new SegmentedControl<>(options, labels);
    }

    public static Chip chip(String label) {
        return new Chip(label);
    }

    public static KeybindField keybind(KeyMapping mapping) {
        return KeybindField.of(mapping);
    }

    public static ColorPicker colorPicker() {
        return new ColorPicker();
    }

    /** A label, the control, and a help or error line. */
    public static FormField field(String label, Element<?> control) {
        return new FormField(label, control);
    }

    // Navigation

    public static <T> Tabs<T> tabs(List<T> options, Function<? super T, String> labels) {
        return new Tabs<>(options, labels);
    }

    public static <T> TabView<T> tabView(List<T> tabs, Function<? super T, String> titles,
                                         Function<? super T, ? extends Element<?>> pages) {
        return new TabView<>(tabs, titles, pages);
    }

    public static <T> Sidebar<T> sidebar() {
        return new Sidebar<>();
    }

    public static Navigator navigator(String title, Supplier<? extends Element<?>> firstPage) {
        return new Navigator(Navigator.Page.of(title, firstPage));
    }

    public static Breadcrumbs breadcrumbs(Navigator navigator) {
        return new Breadcrumbs(navigator);
    }

    public static Pagination pagination(int pages) {
        return new Pagination(pages);
    }

    public static Disclosure disclosure(String title, Element<?> content) {
        return new Disclosure(title, content);
    }

    // Data

    public static <T> ListView<T> list(List<T> items, Function<? super T, ? extends Element<?>> rows) {
        return new ListView<>(items, rows);
    }

    public static <T> ListView<T> list(Observable<? extends List<T>> items, Function<? super T, ? extends Element<?>> rows) {
        return new ListView<>(items, rows);
    }

    public static <T> Table<T> table(List<T> items) {
        return new Table<>(items);
    }

    public static <T> Table<T> table(Observable<? extends List<T>> items) {
        return new Table<>(items);
    }

    public static <T> TreeView<T> tree(List<T> roots, Function<? super T, ? extends List<T>> children,
                                       Function<? super T, ? extends Element<?>> labels) {
        return new TreeView<>(roots, children, labels);
    }

    public static KeyValueList keyValues() {
        return new KeyValueList();
    }

    public static LineChart lineChart(Series series) {
        return new LineChart(series);
    }

    public static BarChart barChart(Series series) {
        return new BarChart(series);
    }

    /** A small line chart without scale, grid or well, for inline trends. */
    public static LineChart sparkline(Series series) {
        LineChart chart = new LineChart(series).grid(false).well(false).labels(false).lineWidth(0.9f);
        chart.size(48, 12);
        return chart;
    }

    // Feedback

    public static ProgressBar progress(float fraction) {
        return new ProgressBar().progress(fraction);
    }

    public static ProgressBar progress(Supplier<Float> fraction) {
        return new ProgressBar().progress(fraction);
    }

    public static Spinner spinner() {
        return new Spinner();
    }

    public static Skeleton skeleton(float width, float height) {
        return new Skeleton(width, height);
    }

    public static Callout callout(Tone tone, String title, String message) {
        return new Callout(tone, title, message);
    }

    public static EmptyState emptyState(Icon icon, String title, String message) {
        return new EmptyState(icon, title, message);
    }

    // Minecraft

    public static ItemView item(ItemStack stack) {
        return new ItemView(stack);
    }

    public static ItemView item(Supplier<ItemStack> stack) {
        return new ItemView(stack);
    }

    public static PlayerHead playerHead(String name) {
        return PlayerHead.of(name);
    }

    /** Minecraft-formatted text, such as a server description. */
    public static McText minecraftText(Component text) {
        return new McText(text);
    }

    // Dynamic content

    /** One element per item of an observable list, matched by key across changes. */
    public static <T> Each<T> each(Observable<? extends List<T>> items, Function<? super T, ?> key,
                                   Function<? super T, ? extends Element<?>> builder) {
        return new Each<>(items, key, builder);
    }

    /** Content shown while a condition holds, fading in and out. */
    public static Conditional when(Observable<Boolean> condition, Supplier<? extends Element<?>> content) {
        return new Conditional(condition, content);
    }

    /** A spinner until the future completes, then content built from its result on the client thread. */
    public static <T> AsyncContent<T> async(CompletableFuture<T> future, Function<? super T, ? extends Element<?>> content) {
        return new AsyncContent<>(future, content);
    }
}
