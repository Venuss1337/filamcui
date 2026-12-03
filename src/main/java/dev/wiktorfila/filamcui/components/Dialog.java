package dev.wiktorfila.filamcui.components;

import dev.wiktorfila.filamcui.layout.Axis;
import dev.wiktorfila.filamcui.layout.Justify;
import dev.wiktorfila.filamcui.style.InteractionState;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Overlay;
import dev.wiktorfila.filamcui.ui.OverlayPlacement;
import dev.wiktorfila.filamcui.ui.UiRoot;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A modal dialog: a title, a message or custom content, and actions. Everything beneath is dimmed and blocked
 * until it closes, and keyboard focus stays inside it.
 *
 * <pre>{@code
 * Dialog.confirm("Delete world?", "This cannot be undone.", "Delete", this::delete).danger().open(root);
 *
 * Dialog.create("Server address")
 *     .content(addressField)
 *     .action("Cancel", null)
 *     .primaryAction("Join", this::join)
 *     .open(root);
 * }</pre>
 *
 * <ul>
 *   <li>Every action closes the dialog first, then runs its callback.</li>
 *   <li>Escape and a click on the dimmed area close it like "Cancel", unless {@link #required()} is set.</li>
 *   <li>Destructive confirmations focus Cancel first, so pressing Enter by habit never destroys anything.</li>
 * </ul>
 */
public final class Dialog {
    private final String title;
    private String message;
    private Element<?> content;
    private final List<Button> actions = new ArrayList<>();
    private boolean required;
    private boolean danger;
    private float width = 260;
    private Runnable onDismiss;
    private Overlay overlay;
    private boolean actionTaken;

    private Dialog(String title) {
        this.title = Objects.requireNonNull(title);
    }

    public static Dialog create(String title) {
        return new Dialog(title);
    }

    /** A confirmation with Cancel and a confirm button that runs {@code onConfirm}. */
    public static Dialog confirm(String title, String message, String confirmLabel, Runnable onConfirm) {
        return create(title).message(message).action("Cancel", null).primaryAction(confirmLabel, onConfirm);
    }

    public Dialog message(String text) {
        message = text;
        return this;
    }

    public Dialog content(Element<?> element) {
        content = element;
        return this;
    }

    /** A secondary action. A null callback only closes the dialog. */
    public Dialog action(String label, Runnable callback) {
        actions.add(button(label, callback, ButtonVariant.GHOST));
        return this;
    }

    /** The main action, shown last and emphasised. */
    public Dialog primaryAction(String label, Runnable callback) {
        actions.add(button(label, callback, ButtonVariant.PRIMARY));
        return this;
    }

    /** Styles the primary action as destructive and focuses the other actions first. */
    public Dialog danger() {
        danger = true;
        for (Button action : actions) {
            if (action.variant() == ButtonVariant.PRIMARY) action.variant(ButtonVariant.DANGER);
        }
        return this;
    }

    /** The dialog can only be closed by its actions. */
    public Dialog required() {
        required = true;
        return this;
    }

    public Dialog width(float units) {
        width = units;
        return this;
    }

    /** Runs when the dialog closes without an action, by Escape or a click outside. */
    public Dialog onDismiss(Runnable callback) {
        onDismiss = callback;
        return this;
    }

    private Button button(String label, Runnable callback, ButtonVariant variant) {
        Button button = new Button(label).variant(danger && variant == ButtonVariant.PRIMARY ? ButtonVariant.DANGER : variant);
        button.onClick(() -> {
            actionTaken = true;
            if (overlay != null) overlay.close();
            if (callback != null) callback.run();
        });
        return button;
    }

    /** Opens the dialog over an interface. */
    public Overlay open(UiRoot root) {
        Objects.requireNonNull(root);
        Flex body = new Flex(Axis.VERTICAL).gap(8);
        body.styleSlot(Slots.DIALOG);
        body.width(width);
        body.add(new Text(title).role(TextRole.HEADING));
        if (message != null && !message.isEmpty()) body.add(new Text(message).secondary());
        if (content != null) body.add(content.margin(2, 0, 0, 0));
        if (!actions.isEmpty()) {
            Flex row = new Flex(Axis.HORIZONTAL).gap(6).justify(Justify.END).margin(6, 0, 0, 0);
            for (Button action : actions) row.add(action);
            body.add(row);
        }
        overlay = root.show(body, OverlayPlacement.centered()).modal().scrim();
        if (required) {
            overlay.dismissOnEscape(false);
        } else {
            overlay.dismissOnOutsideClick();
        }
        overlay.onClose(() -> {
            if (!actionTaken && onDismiss != null) onDismiss.run();
        });
        // Focus the safest action: the first one for destructive dialogs, otherwise the primary.
        if (!actions.isEmpty()) {
            Button initial = danger ? actions.getFirst() : actions.getLast();
            boolean keyboard = root.focused() != null && InteractionState.FOCUSED.in(root.focused().states());
            root.focus(initial, keyboard);
        }
        return overlay;
    }

    /** Opens the dialog over the interface that {@code anyElement} belongs to. */
    public Overlay open(Element<?> anyElement) {
        return open(Objects.requireNonNull(anyElement.root(), "The element must be part of a live interface"));
    }
}
