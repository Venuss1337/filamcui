package dev.wiktorfila.filamcui.internal;

import dev.wiktorfila.filamcui.text.TextStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

/** Single-line text layout and glyph submission. Positions use unhinted advances and kern pairs. */
public final class TextLayout {
    // Minecraft's font has 7-unit capitals. Fallback text is scaled to the requested cap height.
    private static final float FALLBACK_CAP = 0.727f;

    private TextLayout() {}

    public static float width(TextStyle style, CharSequence text) {
        FontFace face = Fonts.get(style.typeface().location());
        if (face == null || !covers(face, text)) return fallbackFont().width(text.toString()) * fallbackScale(style);
        return advance(face, style, text);
    }

    public static float capHeight(TextStyle style) {
        FontFace face = Fonts.get(style.typeface().location());
        return face == null ? style.size() * FALLBACK_CAP : style.size() * face.capHeight / face.unitsPerEm;
    }

    public static float ascent(TextStyle style) {
        FontFace face = Fonts.get(style.typeface().location());
        return face == null ? 7 * fallbackScale(style) : style.size() * face.ascender / face.unitsPerEm;
    }

    public static float descent(TextStyle style) {
        FontFace face = Fonts.get(style.typeface().location());
        return face == null ? 2 * fallbackScale(style) : -style.size() * face.descender / face.unitsPerEm;
    }

    public static boolean covers(TextStyle style, CharSequence text) {
        FontFace face = Fonts.get(style.typeface().location());
        return face != null && covers(face, text);
    }

    private static boolean covers(FontFace face, CharSequence text) {
        for (int i = 0; i < text.length(); ) {
            int codepoint = Character.codePointAt(text, i);
            if (face.glyph(codepoint) == 0 && !Character.isWhitespace(codepoint)) return false;
            i += Character.charCount(codepoint);
        }
        return true;
    }

    private static float advance(FontFace face, TextStyle style, CharSequence text) {
        float scale = style.size() / face.unitsPerEm;
        float tracking = style.tracking() * style.size();
        float pen = 0;
        int previous = 0;
        int count = 0;
        for (int i = 0; i < text.length(); ) {
            int codepoint = Character.codePointAt(text, i);
            int glyph = face.glyph(codepoint);
            if (previous != 0) pen += face.kerning(previous, glyph) * scale;
            pen += face.advance(glyph) * scale + tracking;
            previous = glyph;
            count++;
            i += Character.charCount(codepoint);
        }
        return count == 0 ? 0 : pen - tracking;
    }

    /** Draws one line with its left edge at x and its baseline at y. Returns false if nothing was visible. */
    public static void draw(GuiGraphicsExtractor graphics, TextStyle style, CharSequence text, float x, float y, int color,
                            ScreenRectangle bounds) {
        FontFace face = Fonts.get(style.typeface().location());
        if (face == null || !covers(face, text)) {
            drawFallback(graphics, style, text, x, y, color);
            return;
        }
        Matrix3x2fc pose = graphics.pose();
        int guiScale = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
        int pixelSize = Math.clamp(Math.round(style.size() * guiScale), 4, 255);
        boolean snap = Math.abs(pose.m00() - 1) < 1e-4f && Math.abs(pose.m11() - 1) < 1e-4f && pose.m01() == 0 && pose.m10() == 0;
        float baseline = snap ? snap(y, pose.m21(), guiScale) : y;
        float scale = style.size() / face.unitsPerEm;
        float tracking = style.tracking() * style.size();
        float unit = 1f / guiScale;

        int capacity = Math.max(1, text.length());
        float[] origins = new float[capacity * 2];
        GlyphAtlas.Glyph[] glyphs = new GlyphAtlas.Glyph[capacity];
        int used = 0;
        TextureSetup page = null;
        float pen = 0;
        int previous = 0;
        Matrix3x2f frozen = new Matrix3x2f(pose);
        for (int i = 0; i < text.length(); ) {
            int codepoint = Character.codePointAt(text, i);
            i += Character.charCount(codepoint);
            int index = face.glyph(codepoint);
            if (previous != 0) pen += face.kerning(previous, index) * scale;
            previous = index;
            float origin = x + pen;
            pen += face.advance(index) * scale + tracking;
            var glyph = GlyphAtlas.glyph(face, index, pixelSize);
            if (glyph == null || glyph.empty()) continue;
            if (page != null && page != glyph.texture()) {
                submit(graphics, frozen, origins, glyphs, used, unit, page, color, bounds);
                origins = new float[capacity * 2];
                glyphs = new GlyphAtlas.Glyph[capacity];
                used = 0;
            }
            page = glyph.texture();
            float left = origin + glyph.left() * unit;
            if (snap) left = snap(left, pose.m20(), guiScale);
            origins[used * 2] = left;
            origins[used * 2 + 1] = baseline - glyph.top() * unit;
            glyphs[used++] = glyph;
        }
        if (page != null) submit(graphics, frozen, origins, glyphs, used, unit, page, color, bounds);
    }

    private static void submit(GuiGraphicsExtractor graphics, Matrix3x2f pose, float[] origins, GlyphAtlas.Glyph[] glyphs, int count,
                               float unit, TextureSetup page, int color, ScreenRectangle bounds) {
        if (count == 0) return;
        graphics.guiRenderState.addGuiElement(new GlyphState(pose, origins, glyphs, count, unit, color, page,
            graphics.scissorStack.peek(), bounds));
    }

    private static float snap(float local, float translation, int guiScale) {
        return Math.round((local + translation) * guiScale) / (float) guiScale - translation;
    }

    private static void drawFallback(GuiGraphicsExtractor graphics, TextStyle style, CharSequence text, float x, float y, int color) {
        float scale = fallbackScale(style);
        graphics.pose().pushMatrix().translate(x, y - 7 * scale).scale(scale, scale);
        try {
            graphics.text(fallbackFont(), Component.literal(text.toString()), 0, 0, color, false);
        } finally {
            graphics.pose().popMatrix();
        }
    }

    private static float fallbackScale(TextStyle style) {
        return style.size() * FALLBACK_CAP / 7;
    }

    private static Font fallbackFont() {
        return Minecraft.getInstance().font;
    }
}
