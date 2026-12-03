#version 330
#extension GL_ARB_separate_shader_objects : require

// Fragment stage of lines: coverage of the band between minus and plus the half width, softened over one pixel
// on each side. The colour is premultiplied.

layout(location = 0) in vec2 stroke;
layout(location = 1) flat in vec4 tint;
layout(location = 0) out vec4 fragColor;

void main() {
    float across = stroke.x;
    float halfWidth = stroke.y;
    float pixel = max(0.0001, fwidth(across));
    // Inside the far edge minus inside the near one: 1 within the line, fading to 0 across one pixel.
    float insideFarEdge = clamp(0.5 + (halfWidth - across) / pixel, 0.0, 1.0);
    float insideNearEdge = clamp(0.5 + (-halfWidth - across) / pixel, 0.0, 1.0);
    fragColor = tint * (insideFarEdge - insideNearEdge);
}
