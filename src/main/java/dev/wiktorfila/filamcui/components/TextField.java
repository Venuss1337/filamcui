package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.style.ControlSize;
import dev.wiktorfila.filamcui.style.InteractionState;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.text.TextEditor;
import dev.wiktorfila.filamcui.text.TextStyle;
import dev.wiktorfila.filamcui.ui.CursorKind;
import dev.wiktorfila.filamcui.ui.Icon;
import dev.wiktorfila.filamcui.ui.Icons;
import dev.wiktorfila.filamcui.ui.KeyPress;
import dev.wiktorfila.filamcui.ui.PaintContext;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntPredicate;

/**
 * A single-line text input.
 *
 * <pre>{@code
 * Ui.textField().placeholder("World name").bind(name).maxLength(32)
 * Ui.searchField().onChange(this::filter)
 * }</pre>
 *
 * <h2>Editing</h2>
 * Click to place the caret, drag to select, double-click to select a word, Shift extends. Arrow keys move by
 * character, with Ctrl (Option on macOS) by word; Home and End jump; Backspace and Delete delete, by word with Ctrl.
 * Select all, copy, cut, paste, undo and redo use the platform's shortcuts. Enter runs {@link #onSubmit}. See
 * {@link TextEditor} for the Unicode rules.
 *
 * <h2>Value</h2>
 * Every edit updates the value immediately; bind it to follow it live. A value changed elsewhere replaces the text
 * unless the field is being edited, so typing is never interrupted.
 *
 * <h2>Validation</h2>
 * {@link #validate} returns an error message for invalid text, or null. Invalid fields show the error state, and
 * {@link #error()} returns the message for a {@code Ui.field} label to display.
 */
public final class TextField extends ValueControl<String, TextField> {
    private static final double BLINK_PERIOD = 1.06;

    private final TextEditor editor = new TextEditor();
    private String placeholder = "";
    private Icon leadingIcon;
    private boolean clearButton;
    private boolean password;
    private ControlSize size = ControlSize.MEDIUM;
    private Consumer<String> submitListener;
    private Function<String, String> validator;
    private String error;
    private float scroll;
    private double lastEdit;
    private boolean selectingWithPointer;

    public TextField() {
        super("");
    }

    @Override
    protected Slot defaultSlot() {
        return Slots.TEXT_FIELD;
    }

    public TextField placeholder(String text) {
        placeholder = Objects.requireNonNull(text);
        return this;
    }

    public TextField leadingIcon(Icon icon) {
        leadingIcon = icon;
        markLayoutDirty();
        return this;
    }

    /** Shows a small clear button while the field has text. */
    public TextField clearButton(boolean value) {
        clearButton = value;
        return this;
    }

    /** Shows bullets instead of the characters. Copying is disabled. */
    public TextField password(boolean value) {
        password = value;
        return this;
    }

    public TextField maxLength(int characters) {
        editor.setMaxLength(characters);
        return this;
    }

    /** Which characters may be typed or pasted. */
    public TextField filter(IntPredicate allowed) {
        editor.setFilter(allowed);
        return this;
    }

    public TextField size(ControlSize value) {
        size = Objects.requireNonNull(value);
        markLayoutDirty();
        return this;
    }

    /** Runs when Enter is pressed, with the current text. */
    public TextField onSubmit(Consumer<String> listener) {
        submitListener = listener;
        return this;
    }

    /** Checks the text after every change. Return an error message, or null when it is valid. */
    public TextField validate(Function<String, String> rule) {
        validator = rule;
        revalidate();
        return this;
    }

    /** The current validation error, or null. */
    public String error() {
        return error;
    }

    @Override
    protected boolean acceptsTextInput() {
        return true;
    }

    @Override
    protected CursorKind cursorKind() {
        return isDisabled() ? null : CursorKind.TEXT;
    }

    @Override
    protected String defaultLabel() {
        return placeholder.isEmpty() ? null : placeholder;
    }

    @Override
    protected String narrationRole() {
        return "text field";
    }

    @Override
    protected String narrationValue() {
        if (password) return editor.length() == 0 ? "empty" : editor.text().codePointCount(0, editor.length()) + " characters";
        return editor.length() == 0 ? "empty" : editor.text();
    }

    @Override
    protected void valueShown(String value, boolean first) {
        String text = value == null ? "" : value;
        // Never overwrite what the player is typing. An outside change while editing shows after editing ends.
        if (!text.equals(editor.text()) && (first || !isFocused())) editor.setText(text);
        revalidate();
    }

    private void edited() {
        lastEdit = root() != null ? root().now() : 0;
        commit(editor.text());
        revalidate();
    }

    private void revalidate() {
        error = validator != null ? validator.apply(editor.text()) : null;
        setState(InteractionState.ERROR, error != null);
    }

    // Layout

    private TextStyle font() {
        Theme theme = effectiveTheme();
        TextStyle fromStyle = mainStyle().resolve(theme, states()).font();
        return fromStyle != null ? fromStyle : theme.font(TextRole.BODY);
    }

    private float iconSpace() {
        Theme theme = effectiveTheme();
        return leadingIcon == null || theme == null ? 0 : theme.sizes().icon() + 4;
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        Theme theme = effectiveTheme();
        if (theme == null) return Size.ZERO;
        var padding = layoutProperties().padding();
        float height = theme.sizes().control(size) - padding.vertical();
        return constraints.clamp(120, Math.max(0, height));
    }

    // Geometry helpers in the content box

    private String display() {
        if (!password) return editor.text();
        return "•".repeat(editor.text().codePointCount(0, editor.length()));
    }

    /** Maps an index in the real text to an index in the displayed text (they differ for passwords). */
    private int displayIndex(int index) {
        if (!password) return index;
        return editor.text().codePointCount(0, index);
    }

    private float widthTo(int index) {
        String shown = display();
        int end = displayIndex(index);
        return end <= 0 ? 0 : font().width(shown.substring(0, Math.min(end, shown.length())));
    }

    /** The text index closest to a horizontal position in content coordinates. */
    private int indexAt(float x) {
        String text = editor.text();
        int best = 0;
        float bestDistance = Math.abs(x);
        int index = 0;
        while (index < text.length()) {
            index += Character.charCount(text.codePointAt(index));
            float distance = Math.abs(widthTo(index) - x);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = index;
            }
        }
        return best;
    }

    private float textLeft() {
        return layoutProperties().padding().left() + iconSpace();
    }

    private float textWidthAvailable() {
        float clear = clearButton && editor.length() > 0 ? 9 : 0;
        return Math.max(1, width() - layoutProperties().padding().horizontal() - iconSpace() - clear);
    }

    private void keepCaretVisible() {
        float caretX = widthTo(editor.caret());
        float available = textWidthAvailable() - 1;
        if (caretX - scroll > available) scroll = caretX - available;
        if (caretX - scroll < 0) scroll = caretX;
        float maxScroll = Math.max(0, widthTo(editor.length()) - available);
        scroll = Math.clamp(scroll, 0, maxScroll);
    }

    // Input

    private boolean onClearButton(PointerEvent event) {
        return clearButton && editor.length() > 0 && event.x() >= width() - layoutProperties().padding().right() - 9;
    }

    @Override
    protected boolean onPointerDown(PointerEvent event) {
        if (!event.isPrimary()) return false;
        if (onClearButton(event)) {
            editor.selectAll();
            editor.deleteSelection();
            edited();
            return true;
        }
        int index = indexAt(event.x() - textLeft() + scroll);
        if (event.clickCount() >= 3) editor.selectAll();
        else if (event.clickCount() == 2) editor.selectWord(index);
        else editor.moveTo(index, event.hasShift());
        selectingWithPointer = event.clickCount() == 1;
        lastEdit = root() != null ? root().now() : 0;
        return true;
    }

    @Override
    protected void onPointerDrag(PointerEvent event) {
        if (!selectingWithPointer) return;
        editor.moveTo(indexAt(event.x() - textLeft() + scroll), true);
        keepCaretVisible();
    }

    @Override
    protected void onPointerUp(PointerEvent event, boolean inside) {
        selectingWithPointer = false;
    }

    @Override
    protected boolean onCharacter(int codepoint) {
        if (editor.insert(Character.toString(codepoint))) {
            edited();
            keepCaretVisible();
        }
        return true;
    }

    @Override
    protected boolean onKey(KeyPress key) {
        if (!isFocused()) return super.onKey(key);
        boolean word = key.hasWordModifier();
        boolean extend = key.hasShift();
        boolean handled = true;
        switch (key.shortcut()) {
            case SELECT_ALL -> editor.selectAll();
            case COPY -> { if (!password && editor.hasSelection()) setClipboard(editor.selectedText()); }
            case CUT -> {
                if (!password && editor.hasSelection()) {
                    setClipboard(editor.selectedText());
                    editor.deleteSelection();
                    edited();
                }
            }
            case PASTE -> {
                String pasted = root() != null ? root().platform().clipboard() : "";
                // Paste a single line: newlines become spaces rather than being dropped silently.
                if (editor.insert(pasted.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' '))) edited();
            }
            case UNDO -> { if (editor.undo()) edited(); }
            case REDO -> { if (editor.redo()) edited(); }
            case NONE -> handled = false;
        }
        if (!handled) {
            handled = true;
            switch (key.key()) {
                case KeyPress.KEY_LEFT -> editor.moveLeft(word, extend);
                case KeyPress.KEY_RIGHT -> editor.moveRight(word, extend);
                case KeyPress.KEY_HOME -> editor.moveHome(extend);
                case KeyPress.KEY_END -> editor.moveEnd(extend);
                case KeyPress.KEY_BACKSPACE -> { if (editor.deleteBackward(word)) edited(); }
                case KeyPress.KEY_DELETE -> { if (editor.deleteForward(word)) edited(); }
                case KeyPress.KEY_RETURN, KeyPress.KEY_KEYPAD_ENTER -> {
                    if (submitListener != null) submitListener.accept(editor.text());
                }
                default -> handled = false;
            }
        }
        if (handled) {
            lastEdit = root() != null ? root().now() : 0;
            keepCaretVisible();
            return true;
        }
        return super.onKey(key);
    }

    private void setClipboard(String text) {
        if (root() != null) root().platform().setClipboard(text);
    }

    @Override
    protected void onFocusChanged(boolean focused) {
        if (focused) {
            lastEdit = root() != null ? root().now() : 0;
        } else {
            // Leaving the field collapses the selection and catches up with any outside change made meanwhile.
            editor.moveTo(editor.caret(), false);
            String bound = value();
            if (bound != null && !bound.equals(editor.text())) editor.setText(bound);
        }
    }

    // Painting

    @Override
    protected void paint(PaintContext context) {
        super.paint(context);
        Theme theme = context.theme();
        TextStyle style = font();
        var padding = layoutProperties().padding();
        float left = context.x() + padding.left();
        float top = context.y() + padding.top();
        float innerHeight = context.height() - padding.vertical();
        float baseline = PaintContext.centeredBaseline(top, innerHeight, style);
        int ink = context.contentColor();

        if (leadingIcon != null) {
            float side = theme.sizes().icon();
            context.icon(leadingIcon, left, top + (innerHeight - side) / 2, side, theme.colors().textTertiary());
        }

        float textX = left + iconSpace();
        Rect textArea = new Rect(textX, context.y(), textWidthAvailable(), context.height());
        boolean focused = isFocused();
        try (var clip = context.clip(textArea)) {
            if (editor.length() == 0) {
                if (!placeholder.isEmpty()) context.text(style, placeholder, textX, baseline, theme.colors().textTertiary());
            } else {
                if (focused && editor.hasSelection()) {
                    float start = widthTo(editor.selectionStart()) - scroll;
                    float end = widthTo(editor.selectionEnd()) - scroll;
                    float highlightTop = baseline - style.capHeight() - 1.5f;
                    float highlightHeight = style.capHeight() + style.descent() + 2.5f;
                    context.rectangle(textX + start, highlightTop, end - start, highlightHeight, theme.colors().selection());
                }
                context.text(style, display(), textX - scroll, baseline, ink);
            }
            boolean blinkOn = ((context.now() - lastEdit) % BLINK_PERIOD) < BLINK_PERIOD / 2 || context.reducedMotion();
            if (focused && blinkOn && !isDisabled()) {
                float caretX = textX + widthTo(editor.caret()) - scroll;
                float caretTop = baseline - style.capHeight() - 1.5f;
                float caretWidth = Math.max(0.5f, theme.shape().line() + 0.25f);
                context.rectangle(caretX - caretWidth / 2, caretTop, caretWidth, style.capHeight() + style.descent() + 2.5f,
                    theme.colors().accent());
            }
        }

        if (clearButton && editor.length() > 0) {
            float side = 6;
            float x = context.right() - padding.right() - side;
            context.icon(Icons.CLOSE, x, top + (innerHeight - side) / 2, side, theme.colors().textTertiary());
        }
    }
}
