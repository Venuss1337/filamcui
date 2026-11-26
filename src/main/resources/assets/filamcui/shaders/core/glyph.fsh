#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;

layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec4 vertexColor;
layout(location = 0) out vec4 fragColor;

void main() {
    float coverage = texture(Sampler0, texCoord0).r;
    // Blending happens in sRGB space, which thins light text on dark surfaces and
    // thickens dark text on light ones. A luminance-dependent curve restores weight.
    float luminance = dot(vertexColor.rgb, vec3(0.2126, 0.7152, 0.0722));
    coverage = pow(coverage, mix(1.2, 0.8, luminance));
    float alpha = vertexColor.a * coverage;
    fragColor = vec4(vertexColor.rgb * alpha, alpha);
}
