#version 330
#extension GL_ARB_separate_shader_objects : require

// Vertex stage of anti-aliased lines and polylines. StrokeState.java writes one quad per segment, a pixel
// wider than the line on each side so the fragment stage has room to soften the edges.
//   UV0.x  signed distance across the line from its centre, in GUI units: minus or plus the quad's half width.
//   UV0.y  half the width of the line itself.

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;
layout(location = 2) in vec4 Color;
layout(location = 0) out vec2 stroke;
layout(location = 1) flat out vec4 tint;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    stroke = UV0;
    tint = vec4(Color.rgb * Color.a, Color.a);
}
