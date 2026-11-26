#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in ivec2 UV1;
layout(location = 4) in ivec2 UV2;
layout(location = 5) in vec2 UV3;
layout(location = 6) in vec4 Normal;
layout(location = 7) in float LineWidth;

layout(location = 0) out vec2 local;
layout(location = 1) out vec4 tint;
layout(location = 2) flat out vec4 radii;
layout(location = 3) flat out vec4 border;
layout(location = 4) flat out vec2 halfSize;
layout(location = 5) flat out vec4 settings;
layout(location = 6) flat out float light;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position.xy, 0.0, 1.0);
    local = UV0;
    tint = Color;
    ivec4 packed = ivec4(UV1, UV2);
    vec4 compressedRadii = vec4(packed & 255) / 255.0;
    halfSize = UV3;
    radii = compressedRadii * compressedRadii * min(halfSize.x, halfSize.y);
    border = vec4((packed >> 8) & 255) / 255.0;
    border.rgb *= border.a;
    settings = vec4(Normal.xy, Position.z, LineWidth);
    light = Normal.z;
}
