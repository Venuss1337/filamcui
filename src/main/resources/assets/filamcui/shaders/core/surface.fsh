#version 330
#extension GL_ARB_separate_shader_objects : require

// Fragment stage of rounded surfaces. The signed distance to a rounded rectangle gives the anti-aliased edge,
// the border band and a soft shadow from a single quad without textures. Frosted surfaces use the GLASS
// pipeline, compiled with FROSTED, which also samples the backdrop images shared by every surface in a frame.

#ifdef FROSTED
#include <minecraft:globals.glsl>
uniform sampler2D Sampler0; // The scene behind the interface at half resolution.
uniform sampler2D Sampler1; // The same image, blurred.
#endif

layout(location = 0) in vec2 fromCenter;
layout(location = 1) in vec4 fillColor;
layout(location = 2) flat in vec4 cornerRadii; // Top left, top right, bottom right, bottom left.
layout(location = 3) flat in vec4 borderColor; // Premultiplied.
layout(location = 4) flat in vec2 halfSize;
layout(location = 5) flat in vec4 effects;
layout(location = 6) flat in float keyLight;
layout(location = 0) out vec4 fragColor;

// Signed distance from this fragment to the edge of the rounded box in GUI units, negative inside. This is the
// usual rounded-box distance, using the radius of the quadrant the fragment lies in.
float distanceToEdge() {
    float radius = fromCenter.y < 0.0
        ? (fromCenter.x < 0.0 ? cornerRadii.x : cornerRadii.y)
        : (fromCenter.x < 0.0 ? cornerRadii.w : cornerRadii.z);
    vec2 corner = abs(fromCenter) - halfSize + radius;
    return length(max(corner, 0.0)) + min(max(corner.x, corner.y), 0.0) - radius;
}

// How much of this pixel lies inside an edge at signed distance edgeDistance, blended over one pixel.
float coverage(float edgeDistance, float pixel) {
    return clamp(0.5 - edgeDistance / pixel, 0.0, 1.0);
}

void main() {
    float grain = effects.x;
    float frost = effects.y;
    float opacity = effects.z;
    float borderWidth = effects.w;

    float edgeDistance = distanceToEdge();
    // The size of one framebuffer pixel in GUI units, so edges stay one pixel soft at any scale or transform.
    float pixel = max(0.0001, fwidth(edgeDistance));
    float outer = coverage(edgeDistance, pixel);

    if (borderWidth < 0.0) {
        // A shadow: the colour fades out over the blur extent beyond the offset and spread shape.
        float blur = -borderWidth;
        fragColor = fillColor * opacity * (1.0 - smoothstep(0.0, blur, edgeDistance));
        return;
    }

    vec4 color = fillColor;
#ifdef FROSTED
    // Frost mixes from the sharp scene towards the blurred one and shows it through the fill's transparency.
    vec2 screenUv = gl_FragCoord.xy / ScreenSize;
    vec3 scene = mix(texture(Sampler0, screenUv).rgb, texture(Sampler1, screenUv).rgb, frost);
    color += vec4(scene, 1.0) * (1.0 - color.a) * frost;
#endif

    if (grain > 0.0) {
        // Grain from a hash of the framebuffer pixel, so it stays still while surfaces move or animate.
        vec3 hash = fract(vec3(gl_FragCoord.xy, gl_FragCoord.x) * 0.1031);
        hash += dot(hash, hash.yzx + 33.33);
        float noise = fract((hash.x + hash.y) * hash.z) - 0.5;
        color.rgb = clamp(color.rgb + noise * grain * 0.24 * color.a, 0.0, color.a);
    }

    vec4 rim = borderColor;
    if (keyLight > 0.0) {
        // A soft light above the surface: a brighter upper rim, a dimmer lower rim and a thin sheen just
        // inside the top edge. Facing is 1 at the top of the box and 0 at the bottom.
        float facing = clamp(-fromCenter.y / max(halfSize.y, 0.0001), -1.0, 1.0) * 0.5 + 0.5;
        rim = min(borderColor * mix(1.0 - 0.65 * keyLight, 1.0 + 0.9 * keyLight, facing * facing), vec4(1.0));
        float reach = min(4.0, 0.35 * min(halfSize.x, halfSize.y));
        float sheen = keyLight * 0.09 * facing * facing * facing * (1.0 - smoothstep(0.0, reach, -edgeDistance));
        color += vec4(vec3(sheen), sheen * 0.5);
    }

    // The border is the band between the outer edge and the edge moved inwards by the border width. There the
    // rim is composited over the fill (premultiplied "over").
    float inner = min(outer, coverage(edgeDistance + borderWidth, pixel));
    vec4 border = rim + color * (1.0 - rim.a);
    fragColor = (color * inner + border * (outer - inner)) * opacity;
}
