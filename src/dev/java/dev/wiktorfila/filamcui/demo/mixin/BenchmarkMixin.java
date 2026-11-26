package dev.wiktorfila.filamcui.demo.mixin;

import dev.wiktorfila.filamcui.demo.Benchmark;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class BenchmarkMixin {
    @Inject(method = "render()V", at = @At("HEAD"))
    private void filamcui$begin(CallbackInfo callback) { Benchmark.beginRender(); }

    @Inject(method = "render()V", at = @At("RETURN"))
    private void filamcui$end(CallbackInfo callback) { Benchmark.endRender(); }
}
