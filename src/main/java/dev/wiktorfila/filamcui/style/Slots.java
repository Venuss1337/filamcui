package dev.wiktorfila.filamcui.style;

/**
 * Every styleable part of the built-in components. Edit one in a theme to change that part everywhere:
 *
 * <pre>{@code
 * Themes.FILA.toBuilder().style(Slots.SWITCH_TRACK, s -> s.checked(c -> c.background(0xFF4CC38A))).build();
 * }</pre>
 *
 * <p>The default of each slot is in {@link DefaultStyles}, computed from the theme's tokens.
 */
public final class Slots {
    private Slots() {}

    // Containers
    public static final Slot PANEL = Slot.of("panel", DefaultStyles::panel);
    public static final Slot CARD = Slot.of("card", DefaultStyles::card);
    public static final Slot WELL = Slot.of("well", DefaultStyles::well);
    public static final Slot HUD = Slot.of("hud", DefaultStyles::hud);
    public static final Slot SEPARATOR = Slot.of("separator", DefaultStyles::separator);
    public static final Slot SCRIM = Slot.of("scrim", DefaultStyles::scrim);

    // Buttons, one slot per variant
    public static final Slot BUTTON_PRIMARY = Slot.of("button.primary", DefaultStyles::buttonPrimary);
    public static final Slot BUTTON_SECONDARY = Slot.of("button.secondary", DefaultStyles::buttonSecondary);
    public static final Slot BUTTON_TINTED = Slot.of("button.tinted", DefaultStyles::buttonTinted);
    public static final Slot BUTTON_OUTLINED = Slot.of("button.outlined", DefaultStyles::buttonOutlined);
    public static final Slot BUTTON_GHOST = Slot.of("button.ghost", DefaultStyles::buttonGhost);
    public static final Slot BUTTON_DANGER = Slot.of("button.danger", DefaultStyles::buttonDanger);

    // Two-state controls
    public static final Slot SWITCH_TRACK = Slot.of("switch.track", DefaultStyles::switchTrack);
    public static final Slot SWITCH_THUMB = Slot.of("switch.thumb", DefaultStyles::thumb);
    public static final Slot CHECKBOX = Slot.of("checkbox", DefaultStyles::checkbox);
    public static final Slot RADIO = Slot.of("radio", DefaultStyles::radio);

    // Sliders and progress
    public static final Slot SLIDER_TRACK = Slot.of("slider.track", DefaultStyles::sliderTrack);
    public static final Slot SLIDER_FILL = Slot.of("slider.fill", DefaultStyles::sliderFill);
    public static final Slot SLIDER_THUMB = Slot.of("slider.thumb", DefaultStyles::thumb);
    public static final Slot PROGRESS_TRACK = Slot.of("progress.track", DefaultStyles::progressTrack);
    public static final Slot PROGRESS_FILL = Slot.of("progress.fill", DefaultStyles::progressFill);

    // Text entry
    public static final Slot TEXT_FIELD = Slot.of("text-field", DefaultStyles::textField);

    // Selection groups
    public static final Slot SEGMENTED_TRACK = Slot.of("segmented.track", DefaultStyles::track);
    public static final Slot SEGMENTED_INDICATOR = Slot.of("segmented.indicator", DefaultStyles::indicator);
    public static final Slot SEGMENT = Slot.of("segmented.segment", DefaultStyles::segment);
    public static final Slot TABS_TRACK = Slot.of("tabs.track", DefaultStyles::track);
    public static final Slot TABS_INDICATOR = Slot.of("tabs.indicator", DefaultStyles::indicator);
    public static final Slot TAB = Slot.of("tabs.tab", DefaultStyles::tab);
    public static final Slot CHIP = Slot.of("chip", DefaultStyles::chip);

    // Lists, navigation and tables
    public static final Slot LIST_ITEM = Slot.of("list.item", DefaultStyles::listItem);
    public static final Slot NAV_ITEM = Slot.of("nav.item", DefaultStyles::navItem);
    public static final Slot NAV_INDICATOR = Slot.of("nav.indicator", DefaultStyles::indicator);
    public static final Slot TABLE_HEADER = Slot.of("table.header", DefaultStyles::tableHeader);

    // Overlays
    public static final Slot POPOVER = Slot.of("popover", DefaultStyles::popover);
    public static final Slot TOOLTIP = Slot.of("tooltip", DefaultStyles::tooltip);
    public static final Slot MENU_ITEM = Slot.of("menu.item", DefaultStyles::menuItem);
    public static final Slot DIALOG = Slot.of("dialog", DefaultStyles::dialog);
    public static final Slot TOAST = Slot.of("toast", DefaultStyles::toast);

    // Small marks
    public static final Slot BADGE = Slot.of("badge", DefaultStyles::badge);
    public static final Slot KEYCAP = Slot.of("keycap", DefaultStyles::keycap);
    public static final Slot CALLOUT = Slot.of("callout", DefaultStyles::callout);
    public static final Slot SCROLLBAR = Slot.of("scrollbar", DefaultStyles::scrollbar);
    public static final Slot SKELETON = Slot.of("skeleton", DefaultStyles::skeleton);
    public static final Slot AVATAR = Slot.of("avatar", DefaultStyles::avatar);
    public static final Slot ITEM_SLOT = Slot.of("item-slot", DefaultStyles::itemSlot);
}
