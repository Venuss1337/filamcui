package dev.wiktorfila.filamcui.mixin;

import dev.wiktorfila.filamcui.internal.Backdrop;
import dev.wiktorfila.filamcui.internal.GlyphAtlas;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
abstract class GuiRendererMixin {
    // The panorama and world are ready. No GUI pass is open while the backdrop is sampled.
    @Inject(method = "prepare()V", at = @At("HEAD"))
    private void filamcui$beginFrame(CallbackInfo callback) {
        Backdrop.beginFrame();
        GlyphAtlas.endExtraction();
    }

    @Inject(method = "close()V", at = @At("HEAD"))
    private void filamcui$close(CallbackInfo callback) {
        Backdrop.close();
    }
}
