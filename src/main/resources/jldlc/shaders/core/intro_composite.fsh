#version 330

uniform sampler2D GlyphSampler;
uniform sampler2D SMapSampler;
uniform sampler2D EmitSampler;
uniform sampler2D MidSampler;
uniform sampler2D WideSampler;

#jldlc_include "intro_block.glsl"
#jldlc_include "intro_ink.glsl"

in vec2 texCoord;
out vec4 fragColor;

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float falloff(float d) {
    return d < 0.5 ? mix(1.0, 0.35, d * 2.0) : mix(0.35, 0.0, d * 2.0 - 1.0);
}

vec3 backdrop(vec2 px, float t, float k) {
    vec3 c = vec3(0.012, 0.008, 0.027);
    if (k <= 0.001) {
        return c;
    }
    float m = max(Screen.x, Screen.y);
    vec2 uv = px * Screen.zw;
    vec4 blobs[3] = vec4[3](
        vec4(0.28 + 0.05 * sin(t * 0.21), 0.64 + 0.04 * cos(t * 0.17), 0.5, 0.042),
        vec4(0.72 + 0.05 * sin(t * 0.21 + 2.1), 0.36 + 0.04 * cos(t * 0.17 + 2.1), 0.55, 0.046),
        vec4(0.5 + 0.05 * sin(t * 0.21 + 4.2), 0.82 + 0.04 * cos(t * 0.17 + 4.2), 0.62, 0.034));
    vec3 tints[3] = vec3[3](ROSE, MAGENTA, VIOLET);
    for (int i = 0; i < 3; i++) {
        float d = length((uv - blobs[i].xy) * Screen.xy) / (blobs[i].z * m);
        if (d < 1.0) {
            c += tints[i] * blobs[i].w * k * falloff(d);
        }
    }
    float unit = Screen.y / 1080.0;
    for (int i = 0; i < 22; i++) {
        float fi = float(i);
        float ph = 6.2832 * hash12(vec2(fi, 2.9));
        vec2 mp = vec2(hash12(vec2(fi, 1.7)) + 0.012 * sin(t * 0.5 + ph),
            fract(hash12(vec2(fi, 9.3)) - t * (0.005 + 0.012 * hash12(vec2(fi, 4.1))))) * Screen.xy;
        float r = (1.0 + pow(hash12(vec2(fi, 7.7)), 2.0) * 6.0) * 3.2 * unit;
        float d = length(px - mp) / r;
        if (d < 1.0) {
            float a = (0.05 + 0.1 * hash12(vec2(fi, 5.5))) * (0.6 + 0.4 * sin(t * 1.2 + ph));
            float f = d < 0.65 ? mix(0.55, 0.4, d / 0.65) : mix(0.4, 0.0, (d - 0.65) / 0.35);
            c += palette(hash12(vec2(fi, 3.3))) * f * a * k;
        }
    }
    float v = smoothstep(0.2 * m, 0.75 * m, length(px - Screen.xy * 0.5));
    return c * (1.0 - 0.65 * v * k);
}

vec3 glowAt(vec2 d, vec3 tint, float halo, float core) {
    float r2 = dot(d, d);
    return tint * halo * exp(-r2 / 0.0065) + vec3(1.0, 0.93, 0.97) * core * exp(-r2 / 0.0009);
}

void main() {
    vec2 px = texCoord * Screen.xy;
    float t = Clock.x;
    float unit = Sig.x * Rect.z / Sig.w;
    vec3 c = backdrop(px, t, Clock.z);

    if (Floor.w > 0.0) {
        float e = length((px - Floor.xy) / vec2(Floor.z * 0.45, Floor.z * 0.09));
        if (e < 1.0) {
            vec3 tint = e < 0.45 ? mix(MAGENTA, VIOLET, e / 0.45) : VIOLET;
            float f = e < 0.45 ? mix(1.0, 0.4, e / 0.45) : mix(0.4, 0.0, (e - 0.45) / 0.55);
            c += tint * f * Floor.w;
        }
    }

    c += texture(WideSampler, texCoord).rgb * 0.55 + texture(MidSampler, texCoord).rgb * 0.7
        + texture(EmitSampler, texCoord).rgb * 0.35;

    vec2 q = sigUv(px);
    if (inside(q)) {
        float a = texture(GlyphSampler, q).r;
        if (a > 0.002) {
            Ink k = inkAt(px, a, q);
            vec3 pearl = mix(vec3(1.0, 0.949, 0.973), vec3(0.937, 0.929, 1.0), clamp(k.u, 0.0, 1.0));
            pearl = pearl * (1.0 - 0.74 * k.dim) + palette(k.u) * (k.fill * 0.22 + k.dim * 0.08);
            float cover = a * k.vis;
            c = mix(c, pearl, cover * k.ink);
            c = mix(c, palette(k.u), cover * max(k.hot * 0.9, k.shine * 0.75));
            c += (vec3(1.0, 0.95, 0.98) * 0.95 + palette(k.u) * 0.7) * cover * k.front + palette(k.u) * cover * k.flow * 0.5;
            c += palette(k.u) * a * k.band * 0.9;
        }
    }

    for (int i = 0; i < 6; i++) {
        vec4 r = Ripple[i];
        if (r.w <= 0.0) {
            continue;
        }
        float e = abs(length((px - r.xy) / vec2(1.0, 0.32)) - r.z);
        float lw = RippleTint[i].w;
        c += RippleTint[i].rgb * r.w * (0.6 * exp(-e * e / (lw * lw)) + 0.12 * exp(-e * e / (16.0 * lw * lw)));
    }

    if (Tip.z > 0.0) {
        vec2 d = (px - Tip.xy) / unit;
        vec3 tint = palette(Tip.w);
        c += glowAt(d, tint, 0.6, 1.0) * Tip.z;
        c += tint * 0.24 * exp(-(d.x * d.x) / 0.08 - (d.y * d.y) / 0.0011) * Tip.z;
    }

    if (Drop.z > 0.0) {
        vec2 d = (px - Drop.xy) / unit;
        d.y /= 1.0 + 1.6 * Drop.w;
        c += glowAt(d * 1.9, palette(0.0), 0.6, 1.0) * Drop.z;
        float tail = 0.05 + 0.32 * Drop.w;
        vec2 l = (px - Drop.xy) / unit;
        if (l.y < 0.0 && l.y > -tail) {
            float w = max(0.012, 1.5 / unit);
            float f = 1.0 + l.y / tail;
            c += mix(palette(0.0), vec3(1.0, 0.86, 0.94), f) * 0.5 * f * exp(-(l.x * l.x) / (w * w)) * Drop.z;
        }
    }

    c += (hash12(px + fract(t * 7.13) * 917.0) - 0.5) * (0.018 + 0.014 * Clock.z);
    fragColor = vec4(max(c, vec3(0.0)), 1.0);
}
