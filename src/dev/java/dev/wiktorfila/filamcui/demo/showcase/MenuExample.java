package dev.wiktorfila.filamcui.demo.showcase;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.ButtonVariant;
import dev.wiktorfila.filamcui.components.Flex;
import dev.wiktorfila.filamcui.components.ItemView;
import dev.wiktorfila.filamcui.components.PlayerHead;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.layout.Anchor;
import dev.wiktorfila.filamcui.screen.ScreenReplacements;
import dev.wiktorfila.filamcui.screen.UiScreen;
import dev.wiktorfila.filamcui.screen.VanillaActions;
import dev.wiktorfila.filamcui.style.ControlSize;
import dev.wiktorfila.filamcui.style.Slots;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.ui.Element;
import dev.wiktorfila.filamcui.ui.Icon;
import dev.wiktorfila.filamcui.ui.Icons;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Example: a redesigned title menu over the panorama. Every button opens the real vanilla screen through
 * {@link VanillaActions}, so the game's own world list, server list and options do the work. The showcase can
 * register it as the title screen replacement for the session; "Classic menu" opens the vanilla one.
 */
public final class MenuExample extends UiScreen {
    public MenuExample(@Nullable Screen parent) {
        super(Component.translatable("narrator.screen.title"), parent);
        setBackgroundDim(true);
    }

    /** As the title screen replacement there is nothing behind it to return to. */
    @Override
    public boolean shouldCloseOnEsc() {
        return parent() != null;
    }

    @Override
    protected Element<?> build() {
        Minecraft minecraft = Minecraft.getInstance();
        var brand = column(
            text("MINECRAFT").role(TextRole.HEADLINE).primary(),
            caption("Java Edition " + SharedConstants.getCurrentVersion().name() + " · FilaMCUI menu")
        ).gap(3);

        var menu = column(
            entry(Icons.CUBE, "Singleplayer", () -> VanillaActions.openSingleplayer(this)),
            entry(Icons.GLOBE, "Multiplayer", () -> VanillaActions.openMultiplayer(this)),
            entry(Icons.STAR, "Realms", () -> VanillaActions.openRealms(this)),
            separator().margin(5, 6, 5, 6),
            entry(Icons.SETTINGS, "Options", () -> VanillaActions.openOptions(this)),
            entry(Icons.LINK, "Language", () -> VanillaActions.openLanguage(this)),
            entry(Icons.EYE, "Accessibility", () -> VanillaActions.openAccessibility(this)),
            separator().margin(5, 6, 5, 6),
            entry(Icons.CLOSE, "Quit game", VanillaActions::quitGame)
        ).gap(1);

        var footer = row(
            button("Classic menu").variant(ButtonVariant.GHOST).size(ControlSize.SMALL)
                .onClick(() -> ScreenReplacements.openOriginal(new TitleScreen())),
            spacer()
        );

        var sidebar = column(brand, spacer(18), menu, spacer(), footer)
            .styleSlot(Slots.PANEL).padding(18, 14, 12, 14)
            .width(176).top(14).bottom(14).left(14);

        var player = row(
            column(text(minecraft.getUser().getName()).role(TextRole.BODY_STRONG), caption("Signed in")).gap(1).align(Align.END),
            PlayerHead.ofLocalPlayer().size(16)
        ).gap(7).align(Align.CENTER).styleSlot(Slots.HUD).padding(6, 8).anchor(Anchor.TOP_RIGHT).margin(14);

        var resume = row(
            ItemView.itemsAvailable() ? item(new ItemStack(Items.GRASS_BLOCK)).slot().size(24)
                : icon(Icons.CUBE).iconSize(16).styleSlot(Slots.ITEM_SLOT).padding(4),
            column(label("CONTINUE PLAYING"), text("Lantern Valley").role(TextRole.BODY_STRONG),
                caption("Survival · demonstration entry")).gap(2),
            button("Play").variant(ButtonVariant.PRIMARY).trailingIcon(Icons.ARROW_RIGHT).onClick(() -> VanillaActions.openSingleplayer(this))
                .margin(0, 0, 0, 10)
        ).gap(9).align(Align.CENTER).styleSlot(Slots.PANEL).padding(10, 12).anchor(Anchor.BOTTOM_RIGHT).margin(14);

        return stack(sidebar, player, resume);
    }

    /** A menu row: an icon and a label that brighten on hover, with the theme's navigation item style. */
    private static Flex entry(Icon icon, String label, Runnable action) {
        return row(icon(icon), text(label).role(TextRole.BODY_STRONG))
            .gap(9).align(Align.CENTER)
            .styleSlot(Slots.NAV_ITEM).minHeight(20)
            .onClick(action);
    }
}
