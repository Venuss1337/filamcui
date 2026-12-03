#version 330
#extension GL_ARB_separate_shader_objects : require

// Fragment stage of text. Glyphs are rasterised once per size into a coverage atlas (GlyphAtlas.java); the red
// channel holds how much of each texel the glyph covers.

uniform sampler2D Sampler0;

layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec4 vertexColor;
layout(location = 0) out vec4 fragColor;

void main() {
    float coverage = texture(Sampler0, texCoord0).r;
    // Blending happens in sRGB space, which thins light text on dark surfaces and thickens dark text on light
    // ones. A curve that depends on the text's luminance restores an even weight.
    float luminance = dot(vertexColor.rgb, vec3(0.2126, 0.7152, 0.0722));
    coverage = pow(coverage, mix(1.2, 0.8, luminance));
    float alpha = vertexColor.a * coverage;
    fragColor = vec4(vertexColor.rgb * alpha, alpha);
}
