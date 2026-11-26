package dev.wiktorfila.filamcui.internal;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.HashMap;
import net.minecraft.client.gui.render.TextureSetup;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.freetype.FT_Bitmap;

/**
 * Render-thread cache of antialiased glyph bitmaps in linear-filtered R8 pages.
 * Pages are released after a long text-free period, on overflow at the next frame, on reload and on shutdown.
 */
public final class GlyphAtlas {
    static final int PAGE_SIZE = 1024;
    private static final int MAX_PAGES = 4;
    private static final int IDLE_FRAMES = 600;
    private static final ArrayList<Page> PAGES = new ArrayList<>();
    private static final HashMap<Long, Glyph> GLYPHS = new HashMap<>();
    private static final ShelfPacker PACKER = new ShelfPacker(PAGE_SIZE, MAX_PAGES);
    private static boolean frameBoundary;
    private static boolean resetPending;
    private static boolean used;
    private static int idleFrames;
    private static long rasterized;

    private GlyphAtlas() {}

    /** A glyph with a one-texel transparent border. Offsets are device pixels from the pen position. */
    record Glyph(TextureSetup texture, int left, int top, int width, int height,
                 float u0, float v0, float u1, float v1) {
        boolean empty() { return width == 0; }
    }

    private static final Glyph EMPTY = new Glyph(null, 0, 0, 0, 0, 0, 0, 0, 0);

    /** Called after GUI extraction for each frame. States from that frame are drawn before the next extraction. */
    public static void endExtraction() {
        frameBoundary = true;
        if (used) {
            idleFrames = 0;
        } else if (!PAGES.isEmpty() && ++idleFrames > IDLE_FRAMES) {
            close();
        }
        used = false;
    }

    /** Null when the atlas is full for this frame. The cache is rebuilt in the next frame. */
    static Glyph glyph(FontFace face, int index, int pixelSize) {
        RenderSystem.assertOnRenderThread();
        if (frameBoundary) {
            frameBoundary = false;
            if (resetPending) close();
        }
        used = true;
        long key = (long) face.serial << 44 | (long) pixelSize << 32 | index;
        Glyph glyph = GLYPHS.get(key);
        if (glyph != null) return glyph;
        if (resetPending) return null;
        glyph = rasterize(face, index, pixelSize);
        if (glyph != null) GLYPHS.put(key, glyph);
        return glyph;
    }

    private static Glyph rasterize(FontFace face, int index, int pixelSize) {
        var slot = face.rasterize(index, pixelSize).glyph();
        FT_Bitmap bitmap = slot.bitmap();
        int width = bitmap.width();
        int height = bitmap.rows();
        if (width == 0 || height == 0) return EMPTY;
        int paddedWidth = width + 2;
        int paddedHeight = height + 2;
        var slotPosition = PACKER.insert(paddedWidth, paddedHeight);
        if (slotPosition == null) {
            resetPending = true;
            return null;
        }
        while (PAGES.size() <= slotPosition.page()) PAGES.add(Page.create(PAGES.size()));
        Page page = PAGES.get(slotPosition.page());
        int pitch = bitmap.pitch();
        var source = bitmap.buffer(Math.abs(pitch) * height);
        try (var image = new NativeImage(NativeImage.Format.LUMINANCE, paddedWidth, paddedHeight, true)) {
            long destination = image.getPointer();
            long sourceAddress = MemoryUtil.memAddress(source);
            for (int row = 0; row < height; row++) {
                long sourceRow = pitch >= 0 ? sourceAddress + (long) row * pitch : sourceAddress + (long) (height - 1 - row) * -pitch;
                MemoryUtil.memCopy(sourceRow, destination + (long) (row + 1) * paddedWidth + 1, width);
            }
            RenderSystem.getDevice().createCommandEncoder().writeToTexture(page.texture, image, 0, 0, slotPosition.x(), slotPosition.y());
        }
        rasterized++;
        float scale = 1f / PAGE_SIZE;
        return new Glyph(page.setup, slot.bitmap_left() - 1, slot.bitmap_top() + 1, paddedWidth, paddedHeight,
            slotPosition.x() * scale, slotPosition.y() * scale,
            (slotPosition.x() + paddedWidth) * scale, (slotPosition.y() + paddedHeight) * scale);
    }

    public static void close() {
        RenderSystem.assertOnRenderThread();
        GLYPHS.clear();
        PACKER.clear();
        resetPending = false;
        idleFrames = 0;
        RuntimeException failure = null;
        for (Page page : PAGES) {
            try {
                page.close();
            } catch (RuntimeException closeFailure) {
                if (failure == null) failure = closeFailure;
                else failure.addSuppressed(closeFailure);
            }
        }
        PAGES.clear();
        if (failure != null) throw failure;
    }

    public static int pages() { return PAGES.size(); }
    public static long estimatedBytes() { return (long) PAGES.size() * PAGE_SIZE * PAGE_SIZE; }
    public static long rasterizedGlyphs() { return rasterized; }

    private record Page(GpuTexture texture, GpuTextureView view, TextureSetup setup) implements AutoCloseable {
        static Page create(int index) {
            var device = RenderSystem.getDevice();
            var texture = device.createTexture(() -> "FilaMCUI glyphs " + index,
                GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, GpuFormat.R8_UNORM, PAGE_SIZE, PAGE_SIZE, 1, 1);
            try {
                var view = device.createTextureView(texture);
                var sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
                return new Page(texture, view, TextureSetup.singleTexture(view, sampler));
            } catch (RuntimeException | Error failure) {
                texture.close();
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
