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

/**
 * Single-line text measurement and glyph submission. Positions use unhinted advances and kern pairs.
 *
 * <h2>Runs and fallback</h2>
 * A line is split into runs. A <em>covered</em> run contains characters the TrueType face has, and is drawn from
 * the glyph atlas. An <em>uncovered</em> run contains characters it lacks, for example Cyrillic or CJK with the
 * bundled Inter subsets, and is drawn with Minecraft's font, which covers most of Unicode through its unifont
 * fallback. Uncovered runs are scaled so their capitals match the face's cap height and sit on the same baseline.
 * Whitespace never starts a new run. {@link #width} and {@link #draw} walk the runs identically, so measured
 * and drawn widths always agree.
 *
 * <h2>The Minecraft typeface</h2>
 * {@link dev.wiktorfila.filamcui.text.Typeface#MINECRAFT} draws the whole line with Minecraft's font at
 * {@code size / 9} scale, so size 9 is vanilla text. Its top left is snapped to device pixels under an unscaled
 * transform, which keeps the pixel font crisp.
 *
 * <p>All methods run on the render thread, because faces and glyphs are owned there.
 */
public final class TextLayout {
    // Minecraft's font has 7-unit capitals, a 9-unit line and 2 units below the baseline.
    private static final float MINECRAFT_CAP = 7;
    private static final float MINECRAFT_LINE = 9;
    private static final float MINECRAFT_DESCENT = 2;
    // Fallback runs inside TrueType text are scaled so Minecraft capitals match this fraction of the size,
    // which is Inter's cap height. Used only when the face is missing; otherwise the face's own cap height is used.
    private static final float DEFAULT_CAP_RATIO = 0.727f;

    private TextLayout() {}

    /**
     * Approximate metrics for unit tests, which have no render thread and therefore no fonts: every character is
     * half an em wide and Inter's vertical proportions are used. Never enabled in the game.
     */
    private static volatile boolean headless;

    public static void useHeadlessMetrics(boolean enabled) {
        headless = enabled;
    }

    private static final float HEADLESS_ADVANCE = 0.5f;

    public static float width(TextStyle style, CharSequence text) {
        if (text.isEmpty()) return 0;
        if (headless) return text.codePoints().count() * style.size() * HEADLESS_ADVANCE + style.tracking() * style.size() * Math.max(0, text.length() - 1);
        if (style.typeface().isMinecraft()) return minecraftWidth(text, 0, text.length()) * minecraftScale(style);
        FontFace face = Fonts.get(style.typeface().location());
        if (face == null) return minecraftWidth(text, 0, text.length()) * fallbackScale(style, null);

        float tracking = style.tracking() * style.size();
        float total = 0;
        int runs = 0;
        for (int start = 0; start < text.length(); ) {
            boolean covered = isCovered(face, Character.codePointAt(text, start));
            int end = runEnd(face, text, start, covered);
            total += covered
                ? coveredWidth(face, style, text, start, end)
                : minecraftWidth(text, start, end) * fallbackScale(style, face);
            runs++;
            start = end;
        }
        return total + tracking * Math.max(0, runs - 1);
    }

    public static float capHeight(TextStyle style) {
        if (headless) return style.size() * DEFAULT_CAP_RATIO;
        if (style.typeface().isMinecraft()) return MINECRAFT_CAP * minecraftScale(style);
        FontFace face = Fonts.get(style.typeface().location());
        return face == null ? style.size() * DEFAULT_CAP_RATIO : style.size() * face.capHeight / face.unitsPerEm;
    }

    public static float ascent(TextStyle style) {
        if (headless) return style.size() * 0.97f;
        if (style.typeface().isMinecraft()) return MINECRAFT_CAP * minecraftScale(style);
        FontFace face = Fonts.get(style.typeface().location());
        return face == null ? MINECRAFT_CAP * fallbackScale(style, null) : style.size() * face.ascender / face.unitsPerEm;
    }

    public static float descent(TextStyle style) {
        if (headless) return style.size() * 0.24f;
        if (style.typeface().isMinecraft()) return MINECRAFT_DESCENT * minecraftScale(style);
        FontFace face = Fonts.get(style.typeface().location());
        return face == null ? MINECRAFT_DESCENT * fallbackScale(style, null) : -style.size() * face.descender / face.unitsPerEm;
    }

    /** True when every character comes from the style's own face, with no fallback runs. */
    public static boolean covers(TextStyle style, CharSequence text) {
        if (headless || style.typeface().isMinecraft()) return true;
        FontFace face = Fonts.get(style.typeface().location());
        if (face == null) return false;
        for (int i = 0; i < text.length(); ) {
            int codepoint = Character.codePointAt(text, i);
            if (!isCovered(face, codepoint)) return false;
            i += Character.charCount(codepoint);
        }
        return true;
    }

    private static boolean isCovered(FontFace face, int codepoint) {
        return face.glyph(codepoint) != 0 || Character.isWhitespace(codepoint);
    }

    /** End of the run that starts at {@code start}. Whitespace joins whichever run it is in. */
    private static int runEnd(FontFace face, CharSequence text, int start, boolean covered) {
        int i = start;
        while (i < text.length()) {
            int codepoint = Character.codePointAt(text, i);
            boolean whitespace = Character.isWhitespace(codepoint);
            if (!whitespace && (face.glyph(codepoint) != 0) != covered) break;
            i += Character.charCount(codepoint);
        }
        return i;
    }

    /** Width of a covered run: advances, kerning between neighbours and tracking between glyphs. */
    private static float coveredWidth(FontFace face, TextStyle style, CharSequence text, int start, int end) {
        float scale = style.size() / face.unitsPerEm;
        float tracking = style.tracking() * style.size();
        float pen = 0;
        int previous = 0;
        int count = 0;
        for (int i = start; i < end; ) {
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

    /** Draws one line with its left edge at x and its baseline at y. */
    public static void draw(GuiGraphicsExtractor graphics, TextStyle style, CharSequence text, float x, float y, int color,
                            ScreenRectangle bounds) {
        if (style.typeface().isMinecraft()) {
            drawMinecraft(graphics, text, 0, text.length(), x, y, minecraftScale(style), color, true);
            return;
        }
        FontFace face = Fonts.get(style.typeface().location());
        if (face == null) {
            drawMinecraft(graphics, text, 0, text.length(), x, y, fallbackScale(style, null), color, false);
            return;
        }

        Matrix3x2fc pose = graphics.pose();
        int guiScale = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
        int pixelSize = Math.clamp(Math.round(style.size() * guiScale), 4, 255);
        boolean snap = isUnscaled(pose);
        float baseline = snap ? snap(y, pose.m21(), guiScale) : y;
        float scale = style.size() / face.unitsPerEm;
        float tracking = style.tracking() * style.size();
        float unit = 1f / guiScale;

        int capacity = Math.max(1, text.length());
        float[] origins = new float[capacity * 2];
        GlyphAtlas.Glyph[] glyphs = new GlyphAtlas.Glyph[capacity];
        int used = 0;
        TextureSetup page = null;
        Matrix3x2f frozen = new Matrix3x2f(pose);
        float pen = 0;

        for (int start = 0; start < text.length(); ) {
            boolean covered = isCovered(face, Character.codePointAt(text, start));
            int end = runEnd(face, text, start, covered);
            if (start > 0) pen += tracking;
            if (!covered) {
                float fallback = fallbackScale(style, face);
                drawMinecraft(graphics, text, start, end, x + pen, y, fallback, color, false);
                pen += minecraftWidth(text, start, end) * fallback;
                start = end;
                continue;
            }
            int previous = 0;
            for (int i = start; i < end; ) {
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
                    // Each submitted state samples one atlas page. Start a new state when the page changes.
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
            // The loop added tracking after the run's last glyph. Remove it: tracking between runs is added at the
            // start of the next run, exactly as width() counts it.
            pen -= tracking;
            start = end;
        }
        if (page != null) submit(graphics, frozen, origins, glyphs, used, unit, page, color, bounds);
    }

    private static void submit(GuiGraphicsExtractor graphics, Matrix3x2f pose, float[] origins, GlyphAtlas.Glyph[] glyphs, int count,
                               float unit, TextureSetup page, int color, ScreenRectangle bounds) {
        if (count == 0) return;
        graphics.guiRenderState.addGuiElement(new GlyphState(pose, origins, glyphs, count, unit, color, page,
            graphics.scissorStack.peek(), bounds));
    }

    private static boolean isUnscaled(Matrix3x2fc pose) {
        return Math.abs(pose.m00() - 1) < 1e-4f && Math.abs(pose.m11() - 1) < 1e-4f && pose.m01() == 0 && pose.m10() == 0;
    }

    /** Rounds a local coordinate so that, after the pose's translation, it lands on a device pixel. */
    private static float snap(float local, float translation, int guiScale) {
        return Math.round((local + translation) * guiScale) / (float) guiScale - translation;
    }

    /**
     * Draws [start, end) with Minecraft's font, scaled so its baseline sits at {@code baseline}. Minecraft's
     * glyphs hang from the top of a 9-unit line whose baseline is 7 units down.
     */
    private static void drawMinecraft(GuiGraphicsExtractor graphics, CharSequence text, int start, int end,
                                      float x, float baseline, float scale, int color, boolean snapToPixels) {
        if (start >= end) return;
        float top = baseline - MINECRAFT_CAP * scale;
        Matrix3x2fc pose = graphics.pose();
        if (snapToPixels && isUnscaled(pose)) {
            int guiScale = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
            x = snap(x, pose.m20(), guiScale);
            top = snap(top, pose.m21(), guiScale);
        }
        graphics.pose().pushMatrix().translate(x, top).scale(scale, scale);
        try {
            String run = text.subSequence(start, end).toString();
            graphics.text(minecraftFont(), Component.literal(run), 0, 0, color, false);
        } finally {
            graphics.pose().popMatrix();
        }
    }

    private static float minecraftWidth(CharSequence text, int start, int end) {
        if (start >= end) return 0;
        return minecraftFont().width(text.subSequence(start, end).toString());
    }

    private static float minecraftScale(TextStyle style) {
        return style.size() / MINECRAFT_LINE;
    }

    /** Scale that gives Minecraft's capitals the cap height of the face, or of Inter when there is no face. */
    private static float fallbackScale(TextStyle style, FontFace face) {
        float capHeight = face == null ? style.size() * DEFAULT_CAP_RATIO : style.size() * face.capHeight / face.unitsPerEm;
        return capHeight / MINECRAFT_CAP;
    }

    private static Font minecraftFont() {
        return Minecraft.getInstance().font;
    }
}
