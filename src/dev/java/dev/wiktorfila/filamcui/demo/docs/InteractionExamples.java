package dev.wiktorfila.filamcui.demo.docs;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.Button;
import dev.wiktorfila.filamcui.components.ButtonVariant;
import dev.wiktorfila.filamcui.components.Dialog;
import dev.wiktorfila.filamcui.components.Flex;
import dev.wiktorfila.filamcui.components.Menu;
import dev.wiktorfila.filamcui.components.Popover;
import dev.wiktorfila.filamcui.components.Toasts;
import dev.wiktorfila.filamcui.state.ListState;
import dev.wiktorfila.filamcui.style.Tone;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icons;
import dev.wiktorfila.filamcui.ui.KeyPress;

/** docs/events.md and the overlay part of docs/components.md */
final class InteractionExamples {
    private InteractionExamples() {}

    // events: clicks and keys
    static Flex editor(ListState<String> notes) {
        var input = textField().placeholder("New note");
        input.onSubmit(text -> {
            if (!text.isBlank()) notes.add(text);
        });
        return column(
            input,
            each(notes, note -> note, note -> text(note)
                .onRightClick(event -> Menu.create()
                    .item(Icons.CLOSE, "Remove", () -> notes.remove(note)).danger()
                    .showAt(input.root(), event.screenX(), event.screenY())))
        ).gap(6).onKeyPress(key -> {
            if (key.hasControl() && key.key() == KeyPress.KEY_DELETE) {
                notes.clear();
                return true;
            }
            return false;
        });
    }

    // events: accessibility
    static Button closeButton(Runnable close) {
        return iconButton(Icons.CLOSE).label("Close settings").tooltip("Close", "Esc").onClick(close);
    }

    // overlays: dialog
    static Button deleteButton(String world, Runnable delete) {
        Button button = button("Delete").variant(ButtonVariant.DANGER);
        return button.onClick(() -> Dialog
            .confirm("Delete “" + world + "”?", "This cannot be undone.", "Delete", delete)
            .danger()
            .open(button));
    }

    // overlays: custom dialog
    static void rename(Element<?> anyElement, String current) {
        var name = textField().value(current);
        Dialog.create("Rename world")
            .content(field("Name", name))
            .action("Cancel", () -> {})
            .primaryAction("Rename", () -> Toasts.show(anyElement.root(), Tone.SUCCESS, "Renamed to " + name.value()))
            .open(anyElement);
    }

    // overlays: menus and popovers
    static Element<?> toolbar() {
        Button more = iconButton(Icons.MORE).label("More actions");
        more.onClick(() -> Menu.create()
            .item("Duplicate", () -> {}).shortcut("Ctrl+D")
            .item("Export…", () -> {})
            .separator()
            .item("Delete", () -> {}).danger()
            .showBelow(more));
        Button info = iconButton(Icons.INFO).label("About");
        info.onClick(() -> Popover.show(info, column(heading("About"), caption("Version 2.0")).gap(3)));
        return row(more, info).gap(4);
    }

    // overlays: context menu
    static Element<?> worldRow(String world) {
        return Menu.contextMenu(row(icon(Icons.CUBE), text(world)).gap(6), () -> Menu.create()
            .item("Open", () -> {})
            .item("Rename", () -> {}));
    }
}
