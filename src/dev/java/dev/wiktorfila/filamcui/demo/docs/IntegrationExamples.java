package dev.wiktorfila.filamcui.demo.docs;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.ButtonVariant;
import dev.wiktorfila.filamcui.components.SampleBuffer;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Anchor;
import dev.wiktorfila.filamcui.screen.ScreenReplacements;
import dev.wiktorfila.filamcui.screen.UiHud;
import dev.wiktorfila.filamcui.screen.UiScreen;
import dev.wiktorfila.filamcui.screen.VanillaActions;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** docs/hud.md and docs/vanilla-integration.md */
final class IntegrationExamples {
    private IntegrationExamples() {}

    static boolean showHud = true;

    // hud: register
    static void registerHud() {
        SampleBuffer frames = new SampleBuffer(90);
        UiHud.register(Identifier.fromNamespaceAndPath("yourmod", "frame_rate"), () -> column(
                row(text(() -> String.valueOf(Minecraft.getInstance().getFps())).role(TextRole.HEADLINE), label("FPS"))
                    .gap(4).align(Align.BASELINE),
                sparkline(frames).size(96, 14)
            ).gap(3).styleSlot(Slots.HUD).anchor(Anchor.TOP_LEFT).margin(8)
                .watch(() -> Minecraft.getInstance().getFrameTimeNs(), nanos -> frames.add(nanos / 1e6f)))
            .visibleWhen(() -> showHud);
    }

    // vanilla: a replacement title screen
    static final class MyTitleScreen extends UiScreen {
        MyTitleScreen() {
            super(Component.translatable("narrator.screen.title"));
        }

        /** Nothing is behind the title screen, so Escape must not close it. */
        @Override
        public boolean shouldCloseOnEsc() {
            return false;
        }

        @Override
        protected Element<?> build() {
            return column(
                title("My modpack"),
                button("Singleplayer").variant(ButtonVariant.PRIMARY).onClick(() -> VanillaActions.openSingleplayer(this)),
                button("Multiplayer").onClick(() -> VanillaActions.openMultiplayer(this)),
                button("Options").leadingIcon(Icons.SETTINGS).onClick(() -> VanillaActions.openOptions(this)),
                button("Classic menu").variant(ButtonVariant.GHOST).onClick(() -> ScreenReplacements.openOriginal(new TitleScreen())),
                button("Quit").variant(ButtonVariant.GHOST).onClick(VanillaActions::quitGame)
            ).gap(6).width(160).anchor(Anchor.CENTER);
        }
    }

    // vanilla: opt in
    static void replaceTitleScreen(boolean enabled) {
        if (enabled) ScreenReplacements.replace(TitleScreen.class, original -> new MyTitleScreen());
        else ScreenReplacements.remove(TitleScreen.class);
    }

    // vanilla: pause screen
    static void replacePauseScreen() {
        ScreenReplacements.replace(PauseScreen.class, original -> UiScreen.create(Component.translatable("menu.game"), null,
            screen -> column(
                title("Paused"),
                button("Back to game").variant(ButtonVariant.PRIMARY).onClick(VanillaActions::returnToGame),
                button("Advancements").onClick(() -> VanillaActions.openAdvancements(screen)),
                button("Options").onClick(() -> VanillaActions.openOptions(screen)),
                button(VanillaActions.isLocalWorld() ? "Save and quit" : "Disconnect").variant(ButtonVariant.DANGER)
                    .onClick(() -> VanillaActions.disconnect(screen))
            ).gap(6).width(180).anchor(Anchor.CENTER)));
    }
}
