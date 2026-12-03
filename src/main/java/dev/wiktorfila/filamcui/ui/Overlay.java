package dev.wiktorfila.filamcui.ui;

import dev.wiktorfila.filamcui.animation.AnimatedFloat;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Content floating above an interface: a popover, menu, dialog, toast or tooltip. Open one with
 * {@link UiRoot#show}, configure it with the fluent methods, and close it with {@link #close()}.
 *
 * <h2>Behavior</h2>
 * <ul>
 *   <li>{@link #modal()} blocks input to everything beneath and keeps keyboard focus inside the overlay. When it
 *   closes, focus returns to the element that had it before.</li>
 *   <li>{@link #scrim()} dims everything beneath.</li>
 *   <li>{@link #dismissOnOutsideClick()} closes the overlay when the player clicks anywhere else. The click that
 *   closes it is consumed, so it never also activates what was beneath.</li>
 *   <li>Escape closes the topmost overlay unless {@link #dismissOnEscape(boolean)} turned that off.</li>
 * </ul>
 *
 * <p>Overlays fade and move in with the theme's enter motion and out with its fade motion. Their content is laid
 * out at its natural size, limited to the screen.
 */
public final class Overlay {
    final Element<?> content;
    final OverlayPlacement placement;
    final AnimatedFloat presence;
    boolean modal;
    boolean scrim;
    boolean dismissOnOutsideClick;
    boolean dismissOnEscape = true;
    boolean pointerTransparent;
    boolean passive;
    Element<?> returnFocusTo;
    private final List<Runnable> closeListeners = new ArrayList<>(1);
    private boolean closing;
    private boolean closed;
    UiRoot root;

    Overlay(Element<?> content, OverlayPlacement placement, AnimatedFloat presence) {
        this.content = Objects.requireNonNull(content);
        this.placement = Objects.requireNonNull(placement);
        this.presence = presence;
    }

    public Overlay modal() {
        modal = true;
        return this;
    }

    public Overlay scrim() {
        scrim = true;
        return this;
    }

    public Overlay dismissOnOutsideClick() {
        dismissOnOutsideClick = true;
        return this;
    }

    public Overlay dismissOnEscape(boolean value) {
        dismissOnEscape = value;
        return this;
    }

    /** Lets clicks pass through the overlay, as tooltips and toasts do. */
    public Overlay pointerTransparent() {
        pointerTransparent = true;
        content.pointerTransparent(true);
        return this;
    }

    /**
     * Takes the overlay out of Escape handling and light dismiss, and never gives it focus. For content that
     * accompanies the interface rather than interrupting it, such as toasts and tooltips.
     */
    public Overlay passive() {
        passive = true;
        dismissOnEscape = false;
        return this;
    }

    /** Runs once after the overlay has closed and left the screen. */
    public Overlay onClose(Runnable listener) {
        Objects.requireNonNull(listener);
        if (closed) listener.run();
        else closeListeners.add(listener);
        return this;
    }

    public Element<?> content() {
        return content;
    }

    /** True from opening until {@link #close()} is called. */
    public boolean isOpen() {
        return !closing && !closed;
    }

    /** Closes with the exit animation. Closing twice does nothing. */
    public void close() {
        if (closing || closed) return;
        closing = true;
        if (root != null) root.overlayClosing(this);
    }

    boolean isClosing() {
        return closing;
    }

    void finishClose() {
        if (closed) return;
        closed = true;
        List<Runnable> listeners = List.copyOf(closeListeners);
        closeListeners.clear();
        for (Runnable listener : listeners) listener.run();
    }
}
