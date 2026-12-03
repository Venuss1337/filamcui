package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.FlexLayout;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.style.InteractionState;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.ui.CursorKind;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.KeyPress;
import dev.wiktorfila.filamcui.ui.Overlay;
import dev.wiktorfila.filamcui.ui.OverlayPlacement;
import dev.wiktorfila.filamcui.ui.PaintContext;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;

/**
 * A text field with suggestions: type freely, or pick one of the matches that appear below as you type. Use it for
 * values from a known set that may also be new, such as a world name, an item ID or a recent server address.
 *
 * <pre>{@code
 * Ui.comboBox(List.of("minecraft:diamond", "minecraft:emerald")).placeholder("Item").bind(itemId)
 * }</pre>
 *
 * <p>Suggestions match case-insensitively anywhere in the text, starts first. Up and Down highlight a suggestion,
 * Enter or a click accepts it, Escape closes the list. Focus stays in the field the whole time.
 */
public final class ComboBox extends ValueControl<String, ComboBox> {
    private static final int MAX_SHOWN = 8;
    private final FlexLayout row = new FlexLayout(Axis.HORIZONTAL);
    private final TextField field = new TextField();
    private final Function<String, List<String>> source;
    private final List<String> matches = new ArrayList<>();
    private int highlighted = -1;
    private Overlay open;
    private SuggestionList list;

    /** Suggestions filtered from a fixed list. */
    public ComboBox(List<String> options) {
        this(query -> filter(List.copyOf(options), query));
    }

    /** Suggestions computed from the text, for example by searching a registry. */
    public ComboBox(Function<String, List<String>> suggestions) {
        super("");
        this.source = Objects.requireNonNull(suggestions);
        field.grow(1);
        field.bind(this::value, this::typed);
        field.onKeyPress(this::navigate);
        field.onSubmit(text -> accept());
        addChild(field);
    }

    private static List<String> filter(List<String> options, String query) {
        String lower = query.toLowerCase(Locale.ROOT);
        List<String> starts = new ArrayList<>();
        List<String> contains = new ArrayList<>();
        for (String option : options) {
            String candidate = option.toLowerCase(Locale.ROOT);
            if (candidate.equals(lower)) continue;
            if (candidate.startsWith(lower)) starts.add(option);
            else if (!lower.isEmpty() && candidate.contains(lower)) contains.add(option);
        }
        starts.addAll(contains);
        return starts;
    }

    public ComboBox placeholder(String text) {
        field.placeholder(text);
        return this;
    }

    /** The inner text field, for validation or a {@link FormField}. */
    public TextField field() {
        return field;
    }

    @Override
    protected boolean defaultFocusable() {
        return false;
    }

    @Override
    protected void valueShown(String value, boolean first) {
    }

    private void typed(String text) {
        commit(text);
        refresh(text);
    }

    private void refresh(String text) {
        matches.clear();
        List<String> found = source.apply(text);
        for (int i = 0; i < found.size() && i < MAX_SHOWN; i++) matches.add(found.get(i));
        highlighted = matches.isEmpty() ? -1 : 0;
        if (matches.isEmpty() || !field.isFocused()) {
            close();
            return;
        }
        if (open == null || !open.isOpen()) {
            if (root() == null) return;
            list = new SuggestionList();
            open = root().show(list, OverlayPlacement.dropdown(this));
        }
        list.rebuild();
    }

    private void close() {
        if (open != null) open.close();
        open = null;
        list = null;
    }

    private boolean navigate(KeyPress key) {
        if (list == null) {
            if (key.isDown()) {
                refresh(field.value());
                return true;
            }
            return false;
        }
        if (key.isDown() || key.isUp()) {
            highlighted = Math.floorMod(highlighted + (key.isDown() ? 1 : -1), matches.size());
            return true;
        }
        if (key.isEscape()) {
            close();
            return true;
        }
        return false;
    }

    private void accept() {
        if (list != null && highlighted >= 0 && highlighted < matches.size()) choose(matches.get(highlighted));
    }

    private void choose(String suggestion) {
        field.value(suggestion);
        commit(suggestion);
        close();
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        if (list != null && !field.isFocused()) close();
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        return row.measure(children(), constraints);
    }

    @Override
    protected void arrangeContent(float x, float y, float width, float height) {
        row.arrange(children(), x, y, width, height);
    }

    /** The suggestions popover. Its rows respond to the pointer but never take focus. */
    private final class SuggestionList extends Container<SuggestionList> {
        private final FlexLayout column = new FlexLayout(Axis.VERTICAL);

        SuggestionList() {
            column.setGap(1);
            setWantsFrames(true);
        }

        @Override
        protected void onFrame() {
            super.onFrame();
            // The keyboard highlight uses the selected state, which menu items style like hover, so pointer and
            // keyboard users see the same thing.
            for (Element<?> child : children()) {
                if (child instanceof Suggestion suggestion) suggestion.highlight(suggestion.index == highlighted);
            }
        }

        @Override
        protected Slot defaultSlot() {
            return Slots.POPOVER;
        }

        void rebuild() {
            clear();
            for (int i = 0; i < matches.size(); i++) add(new Suggestion(i));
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

    private final class Suggestion extends Element<Suggestion> {
        private final int index;

        Suggestion(int index) {
            this.index = index;
        }

        void highlight(boolean on) {
            setState(InteractionState.SELECTED, on);
        }

        @Override
        protected Slot defaultSlot() {
            return Slots.MENU_ITEM;
        }

        @Override
        protected CursorKind cursorKind() {
            return CursorKind.POINTER;
        }

        @Override
        protected Size measureContent(Constraints constraints) {
            Theme theme = effectiveTheme();
            if (theme == null || index >= matches.size()) return Size.ZERO;
            return constraints.clamp(theme.font(TextRole.BODY).width(matches.get(index)) + 8, theme.sizes().controlMedium() - 2);
        }

        @Override
        protected boolean onPointerDown(PointerEvent event) {
            return event.isPrimary();
        }

        @Override
        protected void onPointerUp(PointerEvent event, boolean inside) {
            if (inside && index < matches.size()) choose(matches.get(index));
        }

        @Override
        protected void paint(PaintContext context) {
            super.paint(context);
            if (index >= matches.size()) return;
            var font = context.theme().font(TextRole.BODY);
            context.text(font, matches.get(index), context.x() + 4, PaintContext.centeredBaseline(context.y(), context.height(), font),
                context.contentColor());
        }
    }
}
