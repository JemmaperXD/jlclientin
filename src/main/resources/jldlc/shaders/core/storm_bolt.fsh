#version 330

uniform sampler2D DepthSampler;

layout(std140) uniform Projection {
    mat4 ProjMat;
};

#jldlc_include "storm_block.glsl"

flat in vec4 box;

out vec4 fragColor;

void main() {
    vec2 px = gl_FragCoord.xy;
    int count = int(BoltInfo.x + 0.5);
    float s = FlashInfo.w;
    float sceneDepth = texelFetch(DepthSampler, ivec2(px), 0).r;
    float radius = max(BoltInfo.y, 4.0);
    float core = 0.0;
    float halo = 0.0;
    float wide = 0.0;
    for (int i = 0; i < 80; i++) {
        if (i >= count) {
            break;
        }
        vec3 a = BoltA[i].xyz * s;
        vec3 b = BoltB[i].xyz * s;
        if (a.z > -0.5 || b.z > -0.5) {
            continue;
        }
        vec2 pa = (vec2(ProjMat[0][0] * a.x + ProjMat[2][0] * a.z, ProjMat[1][1] * a.y + ProjMat[2][1] * a.z) / -a.z * 0.5 + 0.5)
            * Target.xy;
        vec2 pb = (vec2(ProjMat[0][0] * b.x + ProjMat[2][0] * b.z, ProjMat[1][1] * b.y + ProjMat[2][1] * b.z) / -b.z * 0.5 + 0.5)
            * Target.xy;
        vec2 lo = min(pa, pb) - radius * 3.0;
        vec2 hi = max(pa, pb) + radius * 3.0;
        if (px.x < lo.x || px.y < lo.y || px.x > hi.x || px.y > hi.y) {
            continue;
        }
        vec2 ab = pb - pa;
        float h = clamp(dot(px - pa, ab) / max(dot(ab, ab), 1.0e-4), 0.0, 1.0);
        float d = length(px - pa - ab * h);
        if (d > radius * 3.0) {
            continue;
        }
        vec3 m = mix(a, b, h);
        vec4 cm = ProjMat * vec4(m, 1.0);
        float pointDepth = cm.z / cm.w * 0.5 + 0.5;
        if (sceneDepth < pointDepth) {
            continue;
        }
        float ppu = ProjMat[1][1] * Target.y * 0.5 / max(-m.z, 1.0);
        float width = max(BoltA[i].w * s * ppu * mix(1.0, 0.9, h), 1.0);
        float bright = BoltB[i].w;
        float x = d / width;
        core = max(core, exp(-x * x * 1.3) * bright);
        float edge = 1.0 - smoothstep(radius * 2.2, radius * 2.9, d);
        halo = max(halo, exp(-d / (radius * 0.3)) * bright * edge);
        wide = max(wide, exp(-d / radius) * bright * edge);
    }
    vec3 c = vec3(0.97, 0.98, 1.0) * core * 2.4 + vec3(0.6, 0.7, 1.0) * (halo * 0.38 + wide * 0.13);
    c *= FlashInfo.y;
    if (max(c.r, max(c.g, c.b)) < 0.002) {
        discard;
    }
    fragColor = vec4(c, 0.0);
}
