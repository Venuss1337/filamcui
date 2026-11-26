package dev.wiktorfila.filamcui.internal;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fc;

/** Mesh vertices are frame-owned arrays. Each groups four vertices into a vanilla GUI quad. */
public record MeshState(Matrix3x2fc pose, float[] xy, int color,
                        TextureSetup textureSetup, RenderPipeline pipeline,
                        ScreenRectangle scissorArea, ScreenRectangle bounds) implements GuiElementRenderState {
    public static final RenderPipeline UNCULLED = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath("filamcui", "pipeline/mesh"))
        .withCull(false)
        .build();

    @Override
    public void buildVertices(VertexConsumer out) {
        for (int i = 0; i < xy.length; i += 2) {
            int vertex = i / 2 & 3;
            var writer = out.addVertexWith2DPose(pose, xy[i], xy[i + 1]);
            if (textureSetup.texure0() != null) {
                writer.setUv(vertex >= 2 ? 1 : 0, vertex == 1 || vertex == 2 ? 1 : 0);
            }
            writer.setColor(color);
        }
    }
}
