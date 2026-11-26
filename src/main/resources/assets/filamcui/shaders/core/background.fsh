#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;
layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec2 stepSize = 1.0 / vec2(textureSize(Sampler0, 0));
#ifdef BLUR
    // One isotropic, bounded filter of the shared half-resolution image.
    vec3 color = texture(Sampler0, texCoord).rgb * 4.0;
    for (int i = 0; i < 12; i++) {
        float angle = float(i) * 0.52359878;
        vec2 direction = vec2(cos(angle), sin(angle)) * stepSize;
        color += texture(Sampler0, texCoord + direction * 2.6).rgb;
        color += texture(Sampler0, texCoord + direction * 5.2).rgb * 0.5;
    }
    fragColor = vec4(color / 22.0, 1.0);
#else
    vec3 color = vec3(0.0);
    for (int y = -1; y <= 1; y += 2) {
        for (int x = -1; x <= 1; x += 2) {
            color += texture(Sampler0, texCoord + vec2(x, y) * stepSize * 0.5).rgb;
        }
    }
    fragColor = vec4(color * 0.25, 1.0);
#endif
}
