#version 330
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec2 stroke;
layout(location = 1) flat in vec4 tint;
layout(location = 0) out vec4 fragColor;

void main() {
    float aa = max(0.0001, fwidth(stroke.x));
    float near = clamp(0.5 + (stroke.y - stroke.x) / aa, 0.0, 1.0);
    float far = clamp(0.5 + (-stroke.y - stroke.x) / aa, 0.0, 1.0);
    fragColor = tint * (near - far);
}
