#version 330
#extension GL_ARB_separate_shader_objects : require

// The two backdrop passes behind frosted glass (Backdrop.java). Each runs once per frame that shows frost, over
// a full-screen triangle, whatever the number of glass surfaces.
//   Without BLUR: downsamples the scene to half resolution. Four bilinear taps at half-texel offsets average a
//   4 by 4 block of source pixels, which avoids the shimmer of skipping pixels.
//   With BLUR: blurs that half-resolution image with one bounded, direction-independent filter. Twelve
//   directions, 30 degrees apart, are sampled at two distances; the weights are 4 for the centre, 1 for the
//   near ring and 0.5 for the far ring, 22 in total.

uniform sampler2D Sampler0;
layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec2 texel = 1.0 / vec2(textureSize(Sampler0, 0));
#ifdef BLUR
    const float THIRTY_DEGREES = 0.52359878;
    vec3 color = texture(Sampler0, texCoord).rgb * 4.0;
    for (int i = 0; i < 12; i++) {
        float angle = float(i) * THIRTY_DEGREES;
        vec2 direction = vec2(cos(angle), sin(angle)) * texel;
        color += texture(Sampler0, texCoord + direction * 2.6).rgb;
        color += texture(Sampler0, texCoord + direction * 5.2).rgb * 0.5;
    }
    fragColor = vec4(color / 22.0, 1.0);
#else
    vec3 color = vec3(0.0);
    for (int y = -1; y <= 1; y += 2) {
        for (int x = -1; x <= 1; x += 2) {
            color += texture(Sampler0, texCoord + vec2(x, y) * texel * 0.5).rgb;
        }
    }
    fragColor = vec4(color * 0.25, 1.0);
#endif
}
