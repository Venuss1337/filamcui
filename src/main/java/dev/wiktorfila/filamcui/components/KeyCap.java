package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;

/**
 * A key drawn as a small key cap, for shortcut lists: "F6", "Shift", "Not bound". {@link #of(KeyMapping)} shows
 * a Minecraft key binding and follows it when the player rebinds it.
 */
public final class KeyCap extends Container<KeyCap> {
    private final Text text;

    public KeyCap(String key) {
        text = new Text(key).singleLine();
        addChild(text);
        shrink(0);
    }

    private KeyCap(Supplier<? extends CharSequence> key) {
        text = new Text(key).singleLine();
        addChild(text);
        shrink(0);
    }

    /** The current key of a binding, or "Not bound". Updates when the player rebinds it. */
    public static KeyCap of(KeyMapping mapping) {
        return new KeyCap(() -> mapping.isUnbound() ? "Not bound" : mapping.getTranslatedKeyMessage().getString());
    }

    @Override
    protected Slot defaultSlot() {
        return Slots.KEYCAP;
    }

    @Override
    protected String defaultLabel() {
        return text.text();
    }
}
