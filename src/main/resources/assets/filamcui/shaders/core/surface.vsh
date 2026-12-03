#version 330
#extension GL_ARB_separate_shader_objects : require

// Vertex stage of rounded surfaces and their shadows. SurfaceState.java writes the vertices.
//
// A surface is one quad, and Minecraft's vertex format has no attributes named for this purpose, so the
// standard ones carry these values:
//   Position.xy  screen position. Position.z: material opacity (surfaces are drawn at a fixed depth).
//   Color        premultiplied fill colour at this corner. A gradient is interpolated across the quad.
//   UV0          position relative to the centre of the rounded box, in GUI units.
//   UV1, UV2     one 16-bit value per corner: top left, top right, bottom right, bottom left.
//                Low byte: square root of the corner radius as a share of the largest possible radius.
//                High byte: one channel of the border colour, in the order red, green, blue, alpha.
//   UV3          half the size of the rounded box.
//   Normal.xyz   grain, frost and key light strengths.
//   LineWidth    border width. Negative for a shadow: then it is minus the blur extent.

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

layout(location = 0) out vec2 fromCenter;
layout(location = 1) out vec4 fillColor;
layout(location = 2) flat out vec4 cornerRadii;
layout(location = 3) flat out vec4 borderColor;
layout(location = 4) flat out vec2 halfSize;
layout(location = 5) flat out vec4 effects;
layout(location = 6) flat out float keyLight;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position.xy, 0.0, 1.0);
    fromCenter = UV0;
    fillColor = Color;
    halfSize = UV3;

    ivec4 corners = ivec4(UV1, UV2);
    // Storing the square root spends the 8 bits where small radii need precision.
    vec4 radiusShare = vec4(corners & 255) / 255.0;
    cornerRadii = radiusShare * radiusShare * min(halfSize.x, halfSize.y);
    borderColor = vec4((corners >> 8) & 255) / 255.0;
    borderColor.rgb *= borderColor.a;

    // Grain, frost, opacity and border width (or minus the shadow blur), unpacked by name in the fragment stage.
    effects = vec4(Normal.xy, Position.z, LineWidth);
    keyLight = Normal.z;
}
