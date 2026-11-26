package dev.wiktorfila.filamcui.internal;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class Pipelines {
    private static final VertexFormat SURFACE_FORMAT = VertexFormat.builder(0)
        .addAttribute("Position", GpuFormat.RGB32_FLOAT)
        .addAttribute("Color", GpuFormat.RGBA8_UNORM)
        .addAttribute("UV0", GpuFormat.RG32_FLOAT)
        .addAttribute("UV1", GpuFormat.RG16_SINT)
        .addAttribute("UV2", GpuFormat.RG16_SINT)
        .addAttribute("UV3", GpuFormat.RG32_FLOAT)
        .addAttribute("Normal", GpuFormat.RGBA8_SNORM)
        .addAttribute("LineWidth", GpuFormat.R32_FLOAT)
        .build();

    static final RenderPipeline SURFACE = surface("surface").build();
    static final RenderPipeline GLASS = surface("glass")
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1)
        .withShaderDefine("FROSTED")
        .build();
    static final RenderPipeline STROKE = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
        .withLocation(id("pipeline/stroke"))
        .withVertexShader(id("core/stroke"))
        .withFragmentShader(id("core/stroke"))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA))
        .withCull(false)
        .build();
    static final RenderPipeline GLYPH = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
        .withLocation(id("pipeline/glyph"))
        .withVertexShader("core/position_tex_color")
        .withFragmentShader(id("core/glyph"))
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA))
        .withCull(false)
        .build();
    static final RenderPipeline DOWNSAMPLE = background("downsample").build();
    static final RenderPipeline BLUR = background("blur").withShaderDefine("BLUR").build();

    private Pipelines() {}

    public static void register() {
        RenderPipelines.register(SURFACE);
        RenderPipelines.register(GLASS);
        RenderPipelines.register(STROKE);
        RenderPipelines.register(GLYPH);
        RenderPipelines.register(DOWNSAMPLE);
        RenderPipelines.register(BLUR);
    }

    private static RenderPipeline.Builder surface(String name) {
        return RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
            .withLocation(id("pipeline/" + name))
            .withVertexShader(id("core/surface"))
            .withFragmentShader(id("core/surface"))
            .withVertexBinding(0, SURFACE_FORMAT)
            .withCull(false)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA));
    }

    private static RenderPipeline.Builder background(String name) {
        return RenderPipeline.builder()
            .withLocation(id("pipeline/" + name))
            .withVertexShader("core/screenquad")
            .withFragmentShader(id("core/background"))
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withCull(false)
            .withColorTargetState(ColorTargetState.DEFAULT);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("filamcui", path);
    }
}
