package dev.wiktorfila.filamcui.internal;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2fc;

/**
 * Frame-owned glyphs from one atlas page: a top-left origin per glyph and a reference to its shared cache
 * entry. Quads are expanded when Minecraft builds vertices, which keeps a text run to a few bytes per glyph.
 */
public record GlyphState(Matrix3x2fc pose, float[] origins, GlyphAtlas.Glyph[] glyphs, int count, float unit, int color,
                         TextureSetup textureSetup, ScreenRectangle scissorArea, ScreenRectangle bounds) implements GuiElementRenderState {
    @Override
    public RenderPipeline pipeline() { return Pipelines.GLYPH; }

    @Override
    public void buildVertices(VertexConsumer out) {
        for (int i = 0; i < count; i++) {
            var glyph = glyphs[i];
            float left = origins[i * 2], top = origins[i * 2 + 1];
            float right = left + glyph.width() * unit, bottom = top + glyph.height() * unit;
            out.addVertexWith2DPose(pose, left, top).setUv(glyph.u0(), glyph.v0()).setColor(color);
            out.addVertexWith2DPose(pose, left, bottom).setUv(glyph.u0(), glyph.v1()).setColor(color);
            out.addVertexWith2DPose(pose, right, bottom).setUv(glyph.u1(), glyph.v1()).setColor(color);
            out.addVertexWith2DPose(pose, right, top).setUv(glyph.u1(), glyph.v0()).setColor(color);
        }
    }
}
