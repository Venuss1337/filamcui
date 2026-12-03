package dev.wiktorfila.filamcui.components;

import com.mojang.blaze3d.platform.InputConstants;
import dev.wiktorfila.filamcui.layout.Constraints;
import dev.wiktorfila.filamcui.layout.Size;
import dev.wiktorfila.filamcui.render.Canvas;
import dev.wiktorfila.filamcui.style.InteractionState;
import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Theme;
import dev.wiktorfila.filamcui.ui.CursorKind;
import dev.wiktorfila.filamcui.ui.KeyPress;
import dev.wiktorfila.filamcui.ui.PaintContext;
import dev.wiktorfila.filamcui.ui.PointerEvent;
import java.util.Objects;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Captures a key for a key binding. Click it, or press Enter while focused, then press the new key. Escape cancels,
 * Backspace or Delete unbinds.
 *
 * <pre>{@code
 * Ui.keybind(openMenuMapping)   // edits a Minecraft key mapping and saves the options
 * }</pre>
 *
 * <p>The value is a Minecraft {@link InputConstants.Key}, so it works with {@link KeyMapping} directly.
 */
public final class KeybindField extends ValueControl<InputConstants.Key, KeybindField> {
    private boolean listening;

    public KeybindField() {
        super(InputConstants.UNKNOWN);
        shrink(0);
    }

    /** Edits a key mapping: shows its key, and on change sets it, refreshes mappings and saves the options. */
    public static KeybindField of(KeyMapping mapping) {
        Objects.requireNonNull(mapping);
        return new KeybindField().bind(() -> InputConstants.getKey(mapping.saveString()), key -> {
            mapping.setKey(key);
            KeyMapping.resetMapping();
            Minecraft.getInstance().options.save();
        });
    }

    @Override
    protected Slot defaultSlot() {
        return Slots.BUTTON_SECONDARY;
    }

    @Override
    protected void valueShown(InputConstants.Key value, boolean first) {
    }

    private String shownText() {
        if (listening) return "Press a key…";
        InputConstants.Key key = value();
        if (key == null || key.equals(InputConstants.UNKNOWN)) return "Not bound";
        return key.getDisplayName().getString();
    }

    @Override
    protected Size measureContent(Constraints constraints) {
        Theme theme = effectiveTheme();
        if (theme == null) return Size.ZERO;
        var font = theme.font(TextRole.BODY_STRONG);
        float width = Math.max(font.width("Press a key…"), font.width(shownText()));
        float height = theme.sizes().controlMedium() - layoutProperties().padding().vertical();
        return constraints.clamp(width, Math.max(0, height));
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
        if (inside && !isDisabled()) startListening();
    }

    private void startListening() {
        listening = true;
        setState(InteractionState.CHECKED, true);
        markLayoutDirty();
    }

    private void stopListening() {
        listening = false;
        setState(InteractionState.CHECKED, false);
        markLayoutDirty();
    }

    @Override
    protected boolean onKey(KeyPress key) {
        if (!isFocused()) return super.onKey(key);
        if (!listening) {
            if (key.isEnter()) {
                startListening();
                return true;
            }
            return super.onKey(key);
        }
        // While listening, every key is the answer, including Tab: the player asked to bind a key.
        if (key.isEscape()) {
            stopListening();
        } else if (key.key() == KeyPress.KEY_BACKSPACE || key.key() == KeyPress.KEY_DELETE) {
            commit(InputConstants.UNKNOWN);
            stopListening();
        } else {
            commit(InputConstants.Type.KEYBOARD.getOrCreate(key.key()));
            stopListening();
        }
        return true;
    }

    @Override
    protected void onFocusChanged(boolean focused) {
        if (!focused && listening) stopListening();
    }

    @Override
    protected String narrationRole() {
        return "key binding";
    }

    @Override
    protected String narrationValue() {
        return shownText();
    }

    @Override
    protected void paint(PaintContext context) {
        super.paint(context);
        Theme theme = context.theme();
        var font = theme.font(TextRole.BODY_STRONG);
        int color = listening ? theme.colors().accent() : context.contentColor();
        context.text(font, shownText(), context.centerX(), PaintContext.centeredBaseline(context.y(), context.height(), font),
            color, Canvas.Align.CENTER);
    }
}
