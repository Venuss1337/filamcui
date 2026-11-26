package dev.wiktorfila.filamcui.internal;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.wiktorfila.filamcui.geometry.Corners;
import dev.wiktorfila.filamcui.geometry.Rect;
import dev.wiktorfila.filamcui.render.Material;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2fc;

public record SurfaceState(Matrix3x2fc pose, Rect box, Rect quad, Corners corners, Material.Gradient fill,
                           float opacity, float frost, float grain, float light, float edge, int border,
                           ScreenRectangle scissorArea, ScreenRectangle bounds) implements GuiElementRenderState {
    @Override
    public RenderPipeline pipeline() { return frost > 0 ? Pipelines.GLASS : Pipelines.SURFACE; }

    @Override
    public TextureSetup textureSetup() {
        return frost > 0 ? Backdrop.sample() : TextureSetup.noTexture();
    }

    @Override
    public void buildVertices(VertexConsumer vertices) {
        float halfWidth = box.width() * 0.5f;
        float halfHeight = box.height() * 0.5f;
        float radiusLimit = Math.min(halfWidth, halfHeight);
        int tl = pack(corners.topLeft(), radiusLimit, border >>> 16);
        int tr = pack(corners.topRight(), radiusLimit, border >>> 8);
        int br = pack(corners.bottomRight(), radiusLimit, border);
        int bl = pack(corners.bottomLeft(), radiusLimit, border >>> 24);
        int start = premultiply(fill.start());
        int end = premultiply(fill.end());
        double angle = Math.toRadians(fill.degrees());
        double dx = start == end ? 1 : Math.cos(angle);
        double dy = start == end ? 0 : Math.sin(angle);
        double span = Math.abs(dx) * quad.width() + Math.abs(dy) * quad.height();
        double horizontal = Math.abs(dx) * quad.width() / span;
        double vertical = Math.abs(dy) * quad.height() / span;
        double topLeft = (dx < 0 ? horizontal : 0) + (dy < 0 ? vertical : 0);
        double bottomLeft = topLeft + Math.copySign(vertical, dy);
        double topRight = topLeft + Math.copySign(horizontal, dx);
        vertex(vertices, quad.x(), quad.y(), halfWidth, halfHeight, tl, tr, br, bl, mix(start, end, topLeft));
        vertex(vertices, quad.x(), quad.bottom(), halfWidth, halfHeight, tl, tr, br, bl, mix(start, end, bottomLeft));
        vertex(vertices, quad.right(), quad.bottom(), halfWidth, halfHeight, tl, tr, br, bl, mix(start, end, bottomLeft + topRight - topLeft));
        vertex(vertices, quad.right(), quad.y(), halfWidth, halfHeight, tl, tr, br, bl, mix(start, end, topRight));
    }

    private void vertex(VertexConsumer out, float x, float y, float hw, float hh,
                        int tl, int tr, int br, int bl, int color) {
        // Surface depth is fixed by the shader. The spare Z channel carries material opacity.
        out.addVertex(pose.m00() * x + pose.m10() * y + pose.m20(),
                pose.m01() * x + pose.m11() * y + pose.m21(), opacity)
            .setColor(color)
            .setUv(x - box.x() - hw, y - box.y() - hh)
            .setUv1(tl, tr)
            .setUv2(br, bl)
            .setUv3(hw, hh)
            .setNormal(grain, frost, light)
            .setLineWidth(edge);
    }

    private static int premultiply(int color) {
        int alpha = color >>> 24;
        return alpha << 24 | scale(color >>> 16, alpha) << 16 | scale(color >>> 8, alpha) << 8 | scale(color, alpha);
    }

    private static int scale(int channel, int alpha) {
        return ((channel & 255) * alpha + 127) / 255;
    }

    private static int mix(int start, int end, double progress) {
        if (start == end) return start;
        return mixChannel(start >>> 24, end >>> 24, progress) << 24
            | mixChannel(start >>> 16, end >>> 16, progress) << 16
            | mixChannel(start >>> 8, end >>> 8, progress) << 8
            | mixChannel(start, end, progress);
    }

    private static int mixChannel(int start, int end, double progress) {
        int a = start & 255;
        return (int) Math.round(a + ((end & 255) - a) * progress);
    }

    // Each short carries a radius in its low byte and one channel of the border in its high byte.
    private static int pack(float radius, float limit, int channel) {
        return (channel & 255) << 8 | Math.round(255 * (float) Math.sqrt(Math.min(radius / limit, 1)));
    }
}
