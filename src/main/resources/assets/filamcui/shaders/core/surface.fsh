#version 330
#extension GL_ARB_separate_shader_objects : require

#ifdef FROSTED
#include <minecraft:globals.glsl>
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
#endif

layout(location = 0) in vec2 local;
layout(location = 1) in vec4 tint;
layout(location = 2) flat in vec4 radii;
layout(location = 3) flat in vec4 border;
layout(location = 4) flat in vec2 halfSize;
layout(location = 5) flat in vec4 settings;
layout(location = 6) flat in float light;
layout(location = 0) out vec4 fragColor;

float distanceToEdge() {
    float radius = local.y < 0.0
        ? (local.x < 0.0 ? radii.x : radii.y)
        : (local.x < 0.0 ? radii.w : radii.z);
    vec2 corner = abs(local) - halfSize + radius;
    return length(max(corner, 0.0)) + min(max(corner.x, corner.y), 0.0) - radius;
}

void main() {
    float d = distanceToEdge();
    float aa = max(0.0001, fwidth(d));
    float outer = clamp(0.5 - d / aa, 0.0, 1.0);
    if (settings.w < 0.0) {
        float falloff = smoothstep(0.0, -settings.w, d);
        fragColor = tint * settings.z * (1.0 - falloff);
        return;
    }

    vec4 material = tint;
#ifdef FROSTED
    vec2 uv = gl_FragCoord.xy / ScreenSize;
    vec3 scene = mix(texture(Sampler0, uv).rgb, texture(Sampler1, uv).rgb, settings.y);
    material += vec4(scene, 1.0) * (1.0 - material.a) * settings.y;
#endif

    if (settings.x > 0.0) {
        // Stable in framebuffer pixels, including during animation.
        vec3 hash = fract(vec3(gl_FragCoord.xy, gl_FragCoord.x) * 0.1031);
        hash += dot(hash, hash.yzx + 33.33);
        float noise = fract((hash.x + hash.y) * hash.z) - 0.5;
        material.rgb = clamp(material.rgb + noise * settings.x * 0.24 * material.a, 0.0, material.a);
    }

    vec4 rim = border;
    if (light > 0.0) {
        // A soft key light above the surface: brighter upper rim, dimmer lower rim
        // and a thin sheen just inside the top edge.
        float facing = clamp(-local.y / max(halfSize.y, 0.0001), -1.0, 1.0) * 0.5 + 0.5;
        rim = min(border * mix(1.0 - 0.65 * light, 1.0 + 0.9 * light, facing * facing), vec4(1.0));
        float reach = min(4.0, 0.35 * min(halfSize.x, halfSize.y));
        float sheen = light * 0.09 * facing * facing * facing * (1.0 - smoothstep(0.0, reach, -d));
        material += vec4(vec3(sheen), sheen * 0.5);
    }
    float inner = min(outer, clamp(0.5 - (d + settings.w) / aa, 0.0, 1.0));
    vec4 stroke = rim + material * (1.0 - rim.a);
    fragColor = (material * inner + stroke * (outer - inner)) * settings.z;
}
