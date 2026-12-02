package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.style.Slot;
import dev.wiktorfila.filamcui.style.Slots;

/**
 * The emphasis of a button. Use one primary button per view for the main action.
 *
 * <ul>
 *   <li>{@link #PRIMARY}: an accent fill, for the main action: Save, Join, Confirm.</li>
 *   <li>{@link #SECONDARY}: a quiet raised film, the default for ordinary actions.</li>
 *   <li>{@link #TINTED}: the accent as a translucent tint, FilaScope's call-to-action style. Emphasis without shouting.</li>
 *   <li>{@link #OUTLINED}: only a border, for secondary actions next to a primary one.</li>
 *   <li>{@link #GHOST}: no chrome until hovered, for toolbars and dense rows.</li>
 *   <li>{@link #DANGER}: destructive actions such as Delete. Confirm them with a dialog.</li>
 * </ul>
 */
public enum ButtonVariant {
    PRIMARY(Slots.BUTTON_PRIMARY),
    SECONDARY(Slots.BUTTON_SECONDARY),
    TINTED(Slots.BUTTON_TINTED),
    OUTLINED(Slots.BUTTON_OUTLINED),
    GHOST(Slots.BUTTON_GHOST),
    DANGER(Slots.BUTTON_DANGER);

    private final Slot slot;

    ButtonVariant(Slot slot) {
        this.slot = slot;
    }

    /** The theme slot that styles buttons of this variant. */
    public Slot slot() {
        return slot;
    }
}
