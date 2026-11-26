package dev.wiktorfila.filamcui.internal;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2fc;

/** Frame-owned axis-aligned rectangles as left, top, right and bottom, with one straight-alpha color each. */
public record ColorQuadState(Matrix3x2fc pose, float[] edges, int[] colors, int count,
                             ScreenRectangle scissorArea, ScreenRectangle bounds) implements GuiElementRenderState {
    @Override
    public RenderPipeline pipeline() { return MeshState.UNCULLED; }

    @Override
    public TextureSetup textureSetup() { return TextureSetup.noTexture(); }

    @Override
    public void buildVertices(VertexConsumer out) {
        for (int i = 0; i < count; i++) {
            float left = edges[i * 4], top = edges[i * 4 + 1], right = edges[i * 4 + 2], bottom = edges[i * 4 + 3];
            int color = colors[i];
            out.addVertexWith2DPose(pose, left, top).setColor(color);
            out.addVertexWith2DPose(pose, left, bottom).setColor(color);
            out.addVertexWith2DPose(pose, right, bottom).setColor(color);
            out.addVertexWith2DPose(pose, right, top).setColor(color);
        }
    }
}
