package dev.wiktorfila.filamcui.internal;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.TextureSetup;

/** Render-thread owner of one pair of half-resolution scene textures. */
public final class Backdrop {
    private static final SizedResource<Images> IMAGES = new SizedResource<>();
    private static TextureSetup current;
    private static boolean used;
    private static long captures;
    private static long allocations;

    private Backdrop() {}

    public static void beginFrame() {
        current = null;
        if (!used && IMAGES.pixels() != 0) close();
        used = false;
    }

    static TextureSetup sample() {
        if (current == null) {
            RenderSystem.assertOnRenderThread();
            var target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
            Images images = IMAGES.get(Math.max(1, (target.width + 1) / 2), Math.max(1, (target.height + 1) / 2), Images::create);
            GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
            try {
                pass(Pipelines.DOWNSAMPLE, target.getColorTextureView(), images.scene.view(), sampler);
                pass(Pipelines.BLUR, images.scene.view(), images.blur.view(), sampler);
                current = TextureSetup.doubleTexture(images.scene.view(), sampler, images.blur.view(), sampler);
                captures++;
            } catch (RuntimeException | Error failure) {
                try {
                    close();
                } catch (RuntimeException | Error cleanup) {
                    failure.addSuppressed(cleanup);
                }
                throw failure;
            }
        }
        used = true;
        return current;
    }

    public static void close() {
        RenderSystem.assertOnRenderThread();
        current = null;
        used = false;
        IMAGES.close();
    }

    public static long estimatedBytes() { return IMAGES.pixels() * 8; }
    public static long captures() { return captures; }
    public static long allocations() { return allocations; }

    private static void pass(RenderPipeline pipeline, GpuTextureView source, GpuTextureView destination, GpuSampler sampler) {
        try (var pass = RenderSystem.getDevice().createCommandEncoder()
            .createRenderPass(() -> pipeline.getLocation().toString(), destination, Optional.empty())) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline));
            pass.setUniform("Sampler0", source, sampler);
            pass.draw(3, 1, 0, 0);
        }
    }

    private record Images(Image scene, Image blur) implements AutoCloseable {
        static Images create(int width, int height) {
            Image scene = Image.create("FilaMCUI scene", width, height);
            try {
                Images images = new Images(scene, Image.create("FilaMCUI blur", width, height));
                allocations++;
                return images;
            } catch (RuntimeException | Error failure) {
                try {
                    scene.close();
                } catch (RuntimeException | Error cleanup) {
                    failure.addSuppressed(cleanup);
                }
                throw failure;
            }
        }

        @Override
        public void close() {
            try {
                blur.close();
            } finally {
                scene.close();
            }
        }
    }

    private record Image(GpuTexture texture, GpuTextureView view) implements AutoCloseable {
        static Image create(String label, int width, int height) {
            var device = RenderSystem.getDevice();
            var texture = device.createTexture(() -> label, GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING,
                GpuFormat.RGBA8_UNORM, width, height, 1, 1);
            try {
                return new Image(texture, device.createTextureView(texture));
            } catch (RuntimeException | Error failure) {
                try {
                    texture.close();
                } catch (RuntimeException | Error cleanup) {
                    failure.addSuppressed(cleanup);
                }
                throw failure;
            }
        }

        @Override
        public void close() {
            try {
                view.close();
            } finally {
                texture.close();
            }
        }
    }
}
