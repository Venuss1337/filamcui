package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.style.ControlSize;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.text.TextBlock;
import dev.wiktorfila.filamcui.text.TextStyle;
import dev.wiktorfila.filamcui.ui.CursorKind;
import dev.wiktorfila.filamcui.ui.Icons;
import dev.wiktorfila.filamcui.ui.KeyPress;
import dev.wiktorfila.filamcui.ui.Overlay;
import dev.wiktorfila.filamcui.ui.OverlayPlacement;
import dev.wiktorfila.filamcui.ui.PaintContext;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Chooses one option from a list that opens below it. Use it for longer lists of options; for two to five options
 * a {@link SegmentedControl} or {@link RadioGroup} shows every choice at once.
 *
 * <pre>{@code
 * Ui.select(List.of(Language.values()), Language::displayName).bind(language)
 * }</pre>
 *
 * <p>Click, Enter, Space or Down opens the list with the current option checked. Up and Down while closed change
 * the selection directly, as native selects do.
 */
public final class Select<T> extends ValueControl<T, Select<T>> {
    private final List<T> options;
    private final List<String> labels = new ArrayList<>();
    private String placeholder = "Choose…";
    private ControlSize size = ControlSize.MEDIUM;
    private Overlay open;

    public Select(List<T> options, Function<? super T, String> labeler) {
        super(null);
        if (options.isEmpty()) throw new IllegalArgumentException("Add at least one option");
        this.options = List.copyOf(options);
        for (T option : this.options) labels.add(Objects.requireNonNull(labeler.apply(option)));
    }

    @Override
    protected Slot defaultSlot() {
        return Slots.TEXT_FIELD;
    }

    public Select<T> placeholder(String text) {
        placeholder = Objects.requireNonNull(text);
        return this;
    }

    public Select<T> size(ControlSize value) {
        size = Objects.requireNonNull(value);
        markLayoutDirty();
        return this;
    }

    @Override
    protected void valueShown(T value, boolean first) {
    }

    private String currentLabel() {
        int index = options.indexOf(value());
        return index >= 0 ? labels.get(index) : null;
    }

    private TextStyle font(Theme theme) {
        return mainStyle().resolve(theme, states()).fontOr(theme.font(TextRole.BODY));
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        Theme theme = effectiveTheme();
        if (theme == null) return Size.ZERO;
        TextStyle font = font(theme);
        float widest = font.width(placeholder);
        for (String label : labels) widest = Math.max(widest, font.width(label));
        float height = theme.sizes().control(size) - layoutProperties().padding().vertical();
        return constraints.clamp(widest + 12, Math.max(0, height));
    }

    @Override
    protected CursorKind cursorKind() {
        return isDisabled() ? null : CursorKind.POINTER;
    }

    @Override
    protected boolean onPointerDown(PointerEvent event) {
        return event.isPrimary();
    }

    @Override
    protected void onPointerUp(PointerEvent event, boolean inside) {
        if (inside && !isDisabled()) openList(false);
    }

    @Override
    protected boolean onKey(KeyPress key) {
        if (!isFocused()) return super.onKey(key);
        if (key.isActivation() || key.isDown() && key.hasAlt()) {
            openList(true);
            return true;
        }
        if (key.isUp() || key.isDown()) {
            int index = options.indexOf(value());
            int next = Math.clamp(index + (key.isUp() ? -1 : 1), 0, options.size() - 1);
            if (index < 0) next = 0;
            commit(options.get(next));
            return true;
        }
        return super.onKey(key);
    }

    private void openList(boolean byKeyboard) {
        if (root() == null || open != null && open.isOpen()) return;
        playClickSound();
        Menu menu = Menu.create();
        for (int i = 0; i < options.size(); i++) {
            T option = options.get(i);
            menu.item(labels.get(i), () -> commit(option)).checked(Objects.equals(option, value()));
        }
        open = menu.open(root(), OverlayPlacement.dropdown(this), byKeyboard);
    }

    @Override
    protected String narrationRole() {
        return "list box";
    }

    @Override
    protected String narrationValue() {
        String current = currentLabel();
        return current != null ? current : "nothing selected";
    }

    @Override
    protected void paint(PaintContext context) {
        super.paint(context);
        Theme theme = context.theme();
        TextStyle font = font(theme);
        var padding = layoutProperties().padding();
        float left = context.x() + padding.left();
        float chevron = 6;
        float available = context.width() - padding.horizontal() - chevron - 4;
        String current = currentLabel();
        String shown = current != null ? current : placeholder;
        int color = current != null ? context.contentColor() : theme.colors().textTertiary();
        TextBlock line = TextBlock.singleLine(shown, TextBlock.TextMeasurer.of(font), available, true);
        String text = line.lines().getFirst().ellipsized()
            ? shown.substring(0, line.lines().getFirst().end()) + TextBlock.ELLIPSIS
            : shown;
        context.text(font, text, left, PaintContext.centeredBaseline(context.y(), context.height(), font), color);
        float chevronX = context.right() - padding.right() - chevron;
        context.icon(Icons.CHEVRON_DOWN, chevronX, context.centerY() - chevron / 2, chevron, theme.colors().textSecondary());
    }
}
