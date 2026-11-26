package dev.wiktorfila.filamcui.internal;

import com.mojang.blaze3d.platform.TextureUtil;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import net.minecraft.client.gui.font.providers.FreeTypeUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FreeType;
import org.lwjgl.util.freetype.TT_OS2;

/** A FreeType face loaded from a resource. Metrics are in font units. Render-thread owned. */
public final class FontFace implements AutoCloseable {
    private static final int CACHED_CODEPOINTS = 0x2600;
    private static int serials;
    final int serial;
    final int unitsPerEm;
    final int ascender;
    final int descender;
    final int capHeight;
    private final ByteBuffer data;
    private final KerningTable kerning;
    private final short[] advances;
    private final int[] cachedGlyphs = new int[CACHED_CODEPOINTS];
    private FT_Face face;

    private FontFace(ByteBuffer data, FT_Face face) {
        this.data = data;
        this.face = face;
        serial = ++serials & 0xFFF;
        unitsPerEm = Short.toUnsignedInt(face.units_per_EM());
        ascender = face.ascender();
        descender = face.descender();
        long os2 = FreeType.FT_Get_Sfnt_Table(face, FreeType.FT_SFNT_OS2);
        int cap = os2 != 0 ? TT_OS2.create(os2).sCapHeight() : 0;
        capHeight = cap > 0 ? cap : Math.round(ascender * 0.7f);
        kerning = KerningTable.parse(data);
        advances = new short[(int) Math.min(face.num_glyphs(), 65535)];
        Arrays.fill(cachedGlyphs, -1);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var advance = stack.mallocCLong(1);
            for (int glyph = 0; glyph < advances.length; glyph++) {
                if (FreeType.FT_Get_Advance(face, glyph, FreeType.FT_LOAD_NO_SCALE, advance) == 0) {
                    advances[glyph] = (short) Math.clamp(advance.get(0), 0, Short.MAX_VALUE);
                }
            }
        }
    }

    static FontFace load(ResourceManager resources, Identifier location) throws IOException {
        ByteBuffer data;
        try (var input = resources.open(location)) {
            data = TextureUtil.readResource(input);
        }
        FT_Face face = null;
        try {
            synchronized (FreeTypeUtil.LIBRARY_LOCK) {
                try (MemoryStack stack = MemoryStack.stackPush()) {
                    PointerBuffer pointer = stack.mallocPointer(1);
                    FreeTypeUtil.assertError(FreeType.FT_New_Memory_Face(FreeTypeUtil.getLibrary(), data, 0, pointer), "Opening " + location);
                    face = FT_Face.create(pointer.get());
                }
                FreeTypeUtil.assertError(FreeType.FT_Select_Charmap(face, FreeType.FT_ENCODING_UNICODE), "Unicode charmap");
            }
            return new FontFace(data, face);
        } catch (RuntimeException failure) {
            if (face != null) {
                synchronized (FreeTypeUtil.LIBRARY_LOCK) {
                    FreeType.FT_Done_Face(face);
                }
            }
            MemoryUtil.memFree(data);
            throw new IOException("Could not load font " + location, failure);
        }
    }

    /** Zero when the face has no glyph for the code point. */
    int glyph(int codepoint) {
        if (codepoint >= 0 && codepoint < CACHED_CODEPOINTS) {
            int cached = cachedGlyphs[codepoint];
            if (cached >= 0) return cached;
            return cachedGlyphs[codepoint] = FreeType.FT_Get_Char_Index(open(), codepoint);
        }
        return FreeType.FT_Get_Char_Index(open(), codepoint);
    }

    int advance(int glyph) {
        return glyph < advances.length ? advances[glyph] : 0;
    }

    int kerning(int left, int right) {
        return kerning.get(left, right);
    }

    /** Loads a light-hinted, antialiased bitmap into the face's glyph slot. */
    FT_Face rasterize(int glyph, int pixelSize) {
        FT_Face current = open();
        FreeTypeUtil.assertError(FreeType.FT_Set_Pixel_Sizes(current, 0, pixelSize), "Setting pixel size");
        FreeTypeUtil.assertError(FreeType.FT_Load_Glyph(current, glyph, FreeType.FT_LOAD_RENDER | FreeType.FT_LOAD_TARGET_LIGHT), "Rendering glyph");
        return current;
    }

    private FT_Face open() {
        if (face == null) throw new IllegalStateException("Font face closed");
        return face;
    }

    @Override
    public void close() {
        if (face != null) {
            synchronized (FreeTypeUtil.LIBRARY_LOCK) {
                FreeType.FT_Done_Face(face);
            }
            face = null;
            MemoryUtil.memFree(data);
        }
    }
}
