package dev.wiktorfila.filamcui.internal;

import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Lazily loaded font faces. Closed with their glyphs on resource reload and shutdown. */
public final class Fonts {
    private static final Logger LOG = LoggerFactory.getLogger("FilaMCUI");
    private static final HashMap<Identifier, FontFace> LOADED = new HashMap<>();
    private static final HashSet<Identifier> FAILED = new HashSet<>();

    private Fonts() {}

    /** Null when the font is missing or unreadable. The failure is logged once per resource generation. */
    public static @Nullable FontFace get(Identifier location) {
        RenderSystem.assertOnRenderThread();
        FontFace face = LOADED.get(location);
        if (face != null || FAILED.contains(location)) return face;
        try {
            face = FontFace.load(Minecraft.getInstance().getResourceManager(), location);
            LOADED.put(location, face);
        } catch (IOException | RuntimeException failure) {
            FAILED.add(location);
            LOG.warn("Using Minecraft's font in place of {}", location, failure);
        }
        return face;
    }

    public static int loaded() {
        return LOADED.size();
    }

    public static void close() {
        RenderSystem.assertOnRenderThread();
        RuntimeException failure = null;
        try {
            GlyphAtlas.close();
        } catch (RuntimeException atlasFailure) {
            failure = atlasFailure;
        }
        for (FontFace face : LOADED.values()) {
            try {
                face.close();
            } catch (RuntimeException closeFailure) {
                if (failure == null) failure = closeFailure;
                else failure.addSuppressed(closeFailure);
            }
        }
        LOADED.clear();
        FAILED.clear();
        if (failure != null) throw failure;
    }
}
