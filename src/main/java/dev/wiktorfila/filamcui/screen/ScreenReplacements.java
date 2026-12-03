package dev.wiktorfila.filamcui.screen;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Opt-in replacement of vanilla screens, such as the title screen or the pause menu, with your own.
 *
 * <pre>{@code
 * // In your client initializer, only when your mod's setting enables it:
 * ScreenReplacements.replace(TitleScreen.class, vanilla -> new MyTitleScreen());
 * ScreenReplacements.replace(PauseScreen.class, vanilla -> new MyPauseScreen());
 * }</pre>
 *
 * <h2>How it works</h2>
 * A mixin on {@code Gui.setScreen} hands every screen Minecraft is about to show to {@link #apply}, including the
 * title screen Minecraft creates itself when there is no world. If a replacement is registered for that exact
 * class, the factory's screen is shown instead. Nothing is replaced unless a mod registers a replacement, and the
 * check is a single map lookup.
 *
 * <h2>Rules</h2>
 * <ul>
 *   <li>Only the exact class is replaced, never subclasses, so other mods' screens that extend a vanilla screen
 *   keep working.</li>
 *   <li>One replacement per class. A second registration for the same class is refused and logged, because two
 *   mods cannot both own the title screen; the first one wins. Use {@link #isReplaced} to check, for example to
 *   offer your replacement as an option only when no other mod has one.</li>
 *   <li>A {@link PauseScreen} without its menu (the F3+Esc pause) is never replaced.</li>
 *   <li>A factory may return null or the vanilla screen itself to decline, for example when a setting is off.</li>
 *   <li>{@link #openOriginal} shows the vanilla screen once, for a "classic menu" button.</li>
 * </ul>
 *
 * <p>Replacements change what the player sees, not what the game does: open vanilla screens for real game
 * actions, for example with {@link VanillaActions}, and never replace server-backed container screens. Call
 * everything here on the client thread.
 */
public final class ScreenReplacements {
    private static final Logger LOG = LoggerFactory.getLogger("FilaMCUI");
    private static final Map<Class<? extends Screen>, Function<Screen, Screen>> REPLACEMENTS = new LinkedHashMap<>();
    private static Screen bypass;

    private ScreenReplacements() {}

    /**
     * Replaces screens of exactly {@code type} with the factory's result. Returns false, and logs, if another
     * replacement is already registered for the type.
     */
    @SuppressWarnings("unchecked")
    public static <T extends Screen> boolean replace(Class<T> type, Function<? super T, ? extends Screen> factory) {
        Objects.requireNonNull(type);
        Objects.requireNonNull(factory);
        if (REPLACEMENTS.containsKey(type)) {
            LOG.warn("A replacement for {} is already registered; ignoring another one", type.getName());
            return false;
        }
        REPLACEMENTS.put(type, screen -> factory.apply((T) screen));
        return true;
    }

    /** Removes the replacement for a type, for example when the player turns your menu off. */
    public static void remove(Class<? extends Screen> type) {
        REPLACEMENTS.remove(type);
    }

    public static boolean isReplaced(Class<? extends Screen> type) {
        return REPLACEMENTS.containsKey(type);
    }

    /** Shows {@code screen} without replacing it, for example the vanilla title screen from a "classic" button. */
    public static void openOriginal(Screen screen) {
        bypass = screen;
        try {
            Minecraft.getInstance().gui.setScreen(screen);
        } finally {
            bypass = null;
        }
    }

    /** Called by the mixin with each screen about to be shown. Returns the screen to show instead, or the same one. */
    public static Screen apply(Screen requested) {
        if (requested == null || REPLACEMENTS.isEmpty() || requested == bypass) return requested;
        if (requested instanceof PauseScreen pause && !pause.showsPauseMenu()) return requested;
        Function<Screen, Screen> factory = REPLACEMENTS.get(requested.getClass());
        if (factory == null) return requested;
        Screen replacement = factory.apply(requested);
        return replacement != null ? replacement : requested;
    }
}
