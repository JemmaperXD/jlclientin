#version 330

uniform sampler2D RawSampler;
uniform sampler2D HistorySampler;
uniform sampler2D DepthSampler;
uniform sampler2D CloudNoise;
uniform sampler2D CloudWeather;
uniform sampler2D HeightSampler;

in vec2 texCoord;
flat in mat4 invProj;

out vec4 fragColor;

#jldlc_include "cloud_lib.glsl"

ivec2 sampledPixel(ivec2 lp) {
    return min(ivec2(floor((vec2(lp) + Jitter.xy) * Target.zw / Target.xy)), ivec2(Target.zw) - 1);
}

void main() {
    ivec2 p = ivec2(gl_FragCoord.xy);
    vec2 pc = vec2(p) + 0.5;
    ivec2 maxLow = ivec2(Target.xy) - 1;
    float depth = texelFetch(DepthSampler, p, 0).r;
    float z0 = linearDepth(depth);
    float tol = 0.03 * z0 + 0.1;

    vec2 u = pc * Target.xy / Target.zw - Jitter.xy;
    ivec2 b = ivec2(floor(u));
    vec2 f = u - vec2(b);
    float ratio = Target.z / Target.x;
    float sharp = 1.6 / (ratio * ratio);
    vec4 cur = vec4(0.0);
    float wsum = 0.0;
    vec4 plain = vec4(0.0);
    for (int j = 0; j <= 1; j++) {
        for (int i = 0; i <= 1; i++) {
            ivec2 lp = clamp(b + ivec2(i, j), ivec2(0), maxLow);
            vec4 c = texelFetch(RawSampler, lp, 0);
            ivec2 sp = sampledPixel(lp);
            float bw = (i == 1 ? f.x : 1.0 - f.x) * (j == 1 ? f.y : 1.0 - f.y);
            vec2 o = vec2(sp) + 0.5 - pc;
            float dz = (linearDepth(texelFetch(DepthSampler, sp, 0).r) - z0) / tol;
            float w = exp(-dot(o, o) * sharp) / (1.0 + dz * dz) + 1.0e-6;
            cur += c * w;
            wsum += w;
            plain += c * bw;
        }
    }
    cur = wsum > 1.0e-4 ? cur / wsum : plain;

    if (Frame.y < 0.5) {
        fragColor = cur;
        return;
    }

    ivec2 c0 = clamp(ivec2(floor(u + 0.5)), ivec2(0), maxLow);
    vec4 m1 = vec4(0.0);
    vec4 m2 = vec4(0.0);
    for (int j = -1; j <= 1; j++) {
        for (int i = -1; i <= 1; i++) {
            vec4 c = texelFetch(RawSampler, clamp(c0 + ivec2(i, j), ivec2(0), maxLow), 0);
            m1 += c;
            m2 += c * c;
        }
    }
    m1 /= 9.0;
    vec4 sigma = sqrt(max(m2 / 9.0 - m1 * m1, vec4(0.0)));
    vec4 lo = m1 - sigma * 1.6 - 2.0 / 255.0;
    vec4 hi = m1 + sigma * 1.6 + 2.0 / 255.0;

    vec3 dir = viewDir(pc);
    float dist;
    vec3 move = CamDelta.xyz;
    if (depth < 1.0) {
        dist = sceneDistance(pc, depth);
    } else {
        float t0;
        float t1;
        dist = slab(Camera.xyz, dir, t0, t1) ? clamp(max(t0, 1.0) + 40.0, 80.0, 8000.0) : 1.0e4;
        move -= vec3(Wind.x, 0.0, Wind.y);
    }
    vec4 clip = ProjMat * (PrevView * vec4(dir * dist + move, 1.0));
    vec2 uv = clip.xy / clip.w * 0.5 + 0.5;
    if (clip.w <= 0.01 || uv.x < 0.0 || uv.y < 0.0 || uv.x > 1.0 || uv.y > 1.0) {
        fragColor = cur;
        return;
    }
    vec4 hist = clamp(texture(HistorySampler, uv), lo, hi);
    vec4 res = mix(hist, cur, 0.1);
    float n = (fract(ign(gl_FragCoord.xy + vec2(5.0, 11.0)) + Frame.x * 0.5698403) - 0.5) / 255.0;
    fragColor = res + n;
}
