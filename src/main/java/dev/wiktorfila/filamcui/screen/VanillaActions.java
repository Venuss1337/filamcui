package dev.wiktorfila.filamcui.screen;

import com.mojang.realmsclient.RealmsMainScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.multiplayer.ClientLevel;

/**
 * The actions of the vanilla title and pause menus, for replacement menus. Each opens the same vanilla screen with
 * the same checks as the vanilla button, so a custom menu never reimplements game logic: the world list, server
 * list, options and disconnecting all stay Minecraft's own.
 *
 * <p>{@code parent} is the screen to return to, usually your menu. Call these on the client thread, typically from
 * a button's click handler.
 */
public final class VanillaActions {
    private VanillaActions() {}

    private static Minecraft minecraft() {
        return Minecraft.getInstance();
    }

    public static void openSingleplayer(Screen parent) {
        minecraft().gui.setScreen(new SelectWorldScreen(parent));
    }

    /** Opens the server list, showing the multiplayer safety notice first if the player has not dismissed it. */
    public static void openMultiplayer(Screen parent) {
        Minecraft minecraft = minecraft();
        Screen screen = minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(parent) : new SafetyScreen(parent);
        minecraft.gui.setScreen(screen);
    }

    public static void openRealms(Screen parent) {
        minecraft().gui.setScreen(new RealmsMainScreen(parent));
    }

    public static void openOptions(Screen parent) {
        minecraft().gui.setScreen(new OptionsScreen(parent, minecraft().options));
    }

    public static void openLanguage(Screen parent) {
        Minecraft minecraft = minecraft();
        minecraft.gui.setScreen(new LanguageSelectScreen(parent, minecraft.options, minecraft.getLanguageManager()));
    }

    public static void openAccessibility(Screen parent) {
        minecraft().gui.setScreen(new AccessibilityOptionsScreen(parent, minecraft().options));
    }

    /** Opens the advancements screen. Only in a world. */
    public static void openAdvancements(Screen parent) {
        Minecraft minecraft = minecraft();
        if (minecraft.player == null) return;
        minecraft.gui.setScreen(new AdvancementsScreen(minecraft.player.connection.getAdvancements(), parent));
    }

    /** Opens the statistics screen. Only in a world. */
    public static void openStatistics(Screen parent) {
        Minecraft minecraft = minecraft();
        if (minecraft.player == null) return;
        minecraft.gui.setScreen(new StatsScreen(parent, minecraft.player.getStats()));
    }

    /** Closes any screen and returns to the game, capturing the mouse, as "Back to Game" does. */
    public static void returnToGame() {
        Minecraft minecraft = minecraft();
        minecraft.gui.setScreen(null);
        minecraft.mouseHandler.grabMouse();
    }

    /**
     * Leaves the world or server, as the pause menu's button does, including its prompt about an unsent player
     * report. {@code current} is the screen to return to if the player cancels that prompt.
     */
    public static void disconnect(Screen current) {
        Minecraft minecraft = minecraft();
        minecraft.getReportingContext().draftReportHandled(minecraft, current,
            () -> minecraft.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE), true);
    }

    /** True in singleplayer and LAN worlds hosted by this game, where disconnecting saves and quits. */
    public static boolean isLocalWorld() {
        return minecraft().isLocalServer();
    }

    public static void quitGame() {
        minecraft().stop();
    }
}
