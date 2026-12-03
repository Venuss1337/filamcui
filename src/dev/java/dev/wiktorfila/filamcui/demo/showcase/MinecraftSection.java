package dev.wiktorfila.filamcui.demo.showcase;

import static dev.wiktorfila.filamcui.components.Ui.*;

import dev.wiktorfila.filamcui.components.Flex;
import dev.wiktorfila.filamcui.components.ItemView;
import dev.wiktorfila.filamcui.components.PlayerHead;
import dev.wiktorfila.filamcui.layout.Align;
import dev.wiktorfila.filamcui.style.TextRole;
import dev.wiktorfila.filamcui.style.Tone;
import dev.wiktorfila.filamcui.ui.Element;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Items, faces, key bindings, formatted game text and live game state. */
final class MinecraftSection {
    private MinecraftSection() {}

    static Element<?> build() {
        Element<?> hotbar = ItemView.itemsAvailable()
            ? hotbar()
            : callout(Tone.ACCENT, "Items appear in a world", "Minecraft binds item data when a world loads, so item stacks "
                + "cannot exist on the title screen. Open the showcase in a world to see them.");

        var faces = row(
            PlayerHead.ofLocalPlayer().size(24),
            column(text(Minecraft.getInstance().getUser().getName()).role(TextRole.BODY_STRONG), caption("You, from your skin")).gap(2),
            spacer(14),
            playerHead("Notch").size(16),
            playerHead("jeb_").size(16),
            caption("Resolved by name in the background")
        ).gap(8).align(Align.CENTER);

        var options = Minecraft.getInstance().options;
        var keys = column(
            row(caption("Inventory"), spacer(), keycap(options.keyInventory)).gap(8),
            row(caption("Chat"), spacer(), keycap(options.keyChat)).gap(8),
            row(caption("Sprint"), spacer(), keycap(options.keySprint)).gap(8)
        ).gap(6).width(170);

        Component motd = Component.literal("Lantern Valley ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
            .append(Component.literal("· survival · ").withStyle(ChatFormatting.GRAY))
            .append(Component.literal("season 4 is live!").withStyle(ChatFormatting.GREEN));
        var text = column(
            minecraftText(motd),
            minecraftText(Component.translatable("menu.singleplayer").withStyle(ChatFormatting.AQUA)),
            caption("Chat components keep their formatting, translations and resource-pack fonts.")
        ).gap(6);

        var live = keyValues()
            .row("Time of day", MinecraftSection::timeOfDay)
            .row("Held item", () -> {
                var player = Minecraft.getInstance().player;
                return player == null ? "Not in a world" : player.getMainHandItem().getHoverName().getString();
            })
            .row("Game paused", () -> Minecraft.getInstance().isPaused() ? "Yes" : "No")
            .width(180);

        return Blocks.page("Minecraft", "Components that use the game itself: items, players, keys and text.",
            Blocks.group("Items", "Rendered by Minecraft, with counts, durability and enchantment glint.", hotbar),
            Blocks.group("Players", null, faces),
            Blocks.group("Key bindings", "Key caps follow the player's own bindings.", keys),
            Blocks.group("Game text", null, text),
            Blocks.group("Live game state", "Read once per frame.", live));
    }

    private static Element<?> hotbar() {
        Flex hotbar = row().gap(2);
        ItemStack[] stacks = {
            new ItemStack(Items.DIAMOND_SWORD), new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.COOKED_BEEF, 32),
            new ItemStack(Items.TORCH, 64), new ItemStack(Items.OAK_PLANKS, 48), new ItemStack(Items.ENDER_PEARL, 12),
            new ItemStack(Items.FIREWORK_ROCKET, 3), new ItemStack(Items.SHIELD), new ItemStack(Items.MAP)};
        for (int i = 0; i < stacks.length; i++) hotbar.add(item(stacks[i]).slot().decorations().selected(i == 0));
        return hotbar;
    }

    private static String timeOfDay() {
        var level = Minecraft.getInstance().level;
        if (level == null) return "Not in a world";
        long ticks = level.getOverworldClockTime() % 24000;
        long minutes = (ticks * 1440 / 24000 + 360) % 1440;
        return String.format(java.util.Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60);
    }
}
