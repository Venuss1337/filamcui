package dev.wiktorfila.filamcui.internal;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.wiktorfila.filamcui.ui.CursorKind;
import dev.wiktorfila.filamcui.ui.KeyPress;
import dev.wiktorfila.filamcui.ui.UiPlatform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/**
 * The game-backed {@link UiPlatform}, plus conversions from vanilla input to FilaMCUI's.
 *
 * <p>Text input needs a vanilla {@link GuiEventListener} as its owner, because Minecraft tracks input-method
 * composition per listener. The hosting screen is that owner, whichever element inside it is being edited.
 */
public final class MinecraftPlatform implements UiPlatform {
    private final GuiEventListener textInputOwner;

    public MinecraftPlatform(GuiEventListener textInputOwner) {
        this.textInputOwner = textInputOwner;
    }

    @Override
    public int guiScale() {
        return Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
    }

    @Override
    public String clipboard() {
        return Minecraft.getInstance().keyboardHandler.getClipboard();
    }

    @Override
    public void setClipboard(String text) {
        Minecraft.getInstance().keyboardHandler.setClipboard(text);
    }

    @Override
    public void textInput(Object owner, boolean active) {
        if (textInputOwner != null) Minecraft.getInstance().onTextInputFocusChange(textInputOwner, active);
    }

    @Override
    public void playClickSound() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    /** Converts a vanilla key event, resolving editing shortcuts with Minecraft's platform conventions. */
    public static KeyPress keyPress(KeyEvent event, boolean repeat) {
        KeyPress.Shortcut shortcut;
        if (event.isSelectAll()) shortcut = KeyPress.Shortcut.SELECT_ALL;
        else if (event.isCopy()) shortcut = KeyPress.Shortcut.COPY;
        else if (event.isCut()) shortcut = KeyPress.Shortcut.CUT;
        else if (event.isPaste()) shortcut = KeyPress.Shortcut.PASTE;
        else if (event.shortcutKey() == 'z' && event.hasControlDownWithQuirk() && !event.hasAltDown()) {
            shortcut = event.hasShiftDown() ? KeyPress.Shortcut.REDO : KeyPress.Shortcut.UNDO;
        } else if (event.shortcutKey() == 'y' && event.hasControlDownWithQuirk() && !event.hasShiftDown() && !event.hasAltDown()) {
            shortcut = KeyPress.Shortcut.REDO;
        } else {
            shortcut = KeyPress.Shortcut.NONE;
        }
        return new KeyPress(event.key(), event.modifiers(), shortcut, repeat);
    }

    public static CursorType cursor(CursorKind kind) {
        return switch (kind) {
            case DEFAULT -> CursorType.DEFAULT;
            case POINTER -> CursorTypes.POINTING_HAND;
            case TEXT -> CursorTypes.IBEAM;
            case RESIZE_HORIZONTAL -> CursorTypes.RESIZE_EW;
            case RESIZE_VERTICAL -> CursorTypes.RESIZE_NS;
            case NOT_ALLOWED -> CursorTypes.NOT_ALLOWED;
        };
    }
}
