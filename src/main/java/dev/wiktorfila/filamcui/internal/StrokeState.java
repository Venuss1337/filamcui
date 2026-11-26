package dev.wiktorfila.filamcui.internal;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2fc;

/** One quad per line segment, with shared strip endpoints. */
public record StrokeState(Matrix3x2fc pose, float[] strip, int color, float halfWidth, float outer,
                          ScreenRectangle scissorArea, ScreenRectangle bounds) implements GuiElementRenderState {
    @Override
    public RenderPipeline pipeline() { return Pipelines.STROKE; }

    @Override
    public TextureSetup textureSetup() { return TextureSetup.noTexture(); }

    @Override
    public void buildVertices(VertexConsumer out) {
        for (int i = 0; i < strip.length - 4; i += 4) {
            vertex(out, i, -outer);
            vertex(out, i + 2, outer);
            vertex(out, i + 6, outer);
            vertex(out, i + 4, -outer);
        }
    }

    private void vertex(VertexConsumer out, int index, float distance) {
        out.addVertexWith2DPose(pose, strip[index], strip[index + 1])
            .setUv(distance, halfWidth)
            .setColor(color);
    }
}
