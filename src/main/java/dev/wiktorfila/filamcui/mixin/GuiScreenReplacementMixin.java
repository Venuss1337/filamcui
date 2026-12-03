package dev.wiktorfila.filamcui.mixin;

import dev.wiktorfila.filamcui.screen.ScreenReplacements;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Lets {@link ScreenReplacements} swap the screen {@code Gui.setScreen} is about to show.
 *
 * <p>Two points are needed. The argument at the head covers screens opened by code. When the argument is null,
 * {@code setScreen} picks a screen itself (the title screen without a world, the death screen, or the restored
 * chat) and assigns it to the same parameter; the STORE point covers those assignments. Both call the same
 * function, which returns its argument unchanged when no replacement applies, so this mixin is inert until a mod
 * registers a replacement.
 */
@Mixin(Gui.class)
abstract class GuiScreenReplacementMixin {
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen filamcui$replaceRequested(Screen screen) {
        return ScreenReplacements.apply(screen);
    }

    @ModifyVariable(method = "setScreen", at = @At("STORE"), argsOnly = true)
    private Screen filamcui$replaceChosen(Screen screen) {
        return ScreenReplacements.apply(screen);
    }
}
