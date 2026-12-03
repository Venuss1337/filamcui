package dev.wiktorfila.filamcui.demo.showcase;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.Button;
import dev.wiktorfila.filamcui.components.ButtonVariant;
import dev.wiktorfila.filamcui.components.Dialog;
import dev.wiktorfila.filamcui.components.Menu;
import dev.wiktorfila.filamcui.components.Popover;
import dev.wiktorfila.filamcui.components.Toasts;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Tone;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icons;

/** Dialogs, menus, popovers, toasts, tooltips and inline feedback. */
final class OverlaysSection {
    private OverlaysSection() {}

    static Element<?> build() {
        Button confirm = button("Delete world…").variant(ButtonVariant.DANGER).leadingIcon(Icons.TRASH);
        confirm.onClick(() -> Dialog.confirm("Delete “Lantern Valley”?",
                "The world and its backups will be removed. This cannot be undone.", "Delete", () ->
                    Toasts.show(confirm.root(), Tone.NEUTRAL, "Nothing was deleted", "This is only a demonstration."))
            .danger().open(confirm));

        Button rename = button("Rename…").leadingIcon(Icons.EDIT);
        rename.onClick(() -> {
            var field = textField().value("Lantern Valley").maxLength(32);
            Dialog.create("Rename world").content(field.fillWidth())
                .action("Cancel", null)
                .primaryAction("Rename", () -> Toasts.show(rename.root(), Tone.SUCCESS, "Renamed", "Now called " + field.value() + "."))
                .open(rename);
        });

        Button more = iconButton(Icons.MORE).variant(ButtonVariant.OUTLINED).tooltip("More actions");
        more.onClick(() -> Menu.create()
            .item(Icons.EDIT, "Rename", () -> {}).shortcut("F2")
            .item(Icons.COPY, "Duplicate", () -> {}).shortcut("Ctrl+D")
            .item(Icons.FOLDER, "Open folder", () -> {})
            .separator()
            .section("Sort by")
            .item("Last played", () -> {}).checked(true)
            .item("Name", () -> {})
            .separator()
            .item(Icons.TRASH, "Delete", () -> {}).danger()
            .showBelow(more));

        Button info = button("Popover").trailingIcon(Icons.CHEVRON_DOWN);
        info.onClick(() -> Popover.show(info, column(
            text("Lantern Valley").role(TextRole.BODY_STRONG),
            caption("Survival · Normal · Last played today"),
            row(button("Play").variant(ButtonVariant.PRIMARY), button("Edit").variant(ButtonVariant.GHOST)).gap(5).margin(4, 0, 0, 0)
        ).gap(3).width(150)));

        var context = row(icon(Icons.MORE).tertiary(), caption("Right-click this area for a context menu"))
            .gap(6).padding(10).styleSlot(Slots.WELL).fillWidth();
        Menu.contextMenu(context, () -> Menu.create()
            .item(Icons.COPY, "Copy coordinates", () -> {})
            .item(Icons.LINK, "Copy share link", () -> {})
            .separator()
            .item("Inspect", () -> {}).disabled());

        Button toastButton = button("Show toasts");
        toastButton.onClick(() -> {
            Toasts.show(toastButton.root(), Tone.SUCCESS, "Settings saved");
            Toasts.show(toastButton.root(), Tone.WARNING, "Low disk space", "Screenshots may fail to save.");
        });

        var tooltips = row(
            button("Hover me").tooltip("A tooltip", "Appears after a short rest and follows you between targets"),
            iconButton(Icons.INFO).variant(ButtonVariant.GHOST).tooltip("Tooltips work on any element"),
            badge("Beta").tone(Tone.ACCENT).tooltip("Badges too")
        ).gap(6).align(Align.CENTER);

        var inline = column(
            callout(Tone.ACCENT, "Profiling is off", "Turn it on to measure frames, ticks and memory.")
                .actions(button("Turn on").variant(ButtonVariant.TINTED)),
            callout(Tone.WARNING, "Unsaved changes", "Leave the page and your edits will be lost."),
            callout(Tone.DANGER, "Could not reach the server", "Check the address and your connection."),
            row(spinner(), caption("Loading worlds…"), spacer(), progress(0.62f).width(120)).gap(8).align(Align.CENTER)
        ).gap(8);

        return Blocks.page("Overlays", "Overlays float above the interface, return focus when closed, and close with Escape.",
            Blocks.group("Dialogs", "Modal: the rest is dimmed and blocked. Destructive dialogs focus Cancel.",
                row(confirm, rename).gap(6)),
            Blocks.group("Menus and popovers", "Arrow keys move through menu items.", column(row(more, info).gap(6), context).gap(8)),
            Blocks.group("Toasts and tooltips", null, column(toastButton, tooltips).gap(8).align(Align.START)),
            Blocks.group("Inline feedback", null, inline));
    }
}
