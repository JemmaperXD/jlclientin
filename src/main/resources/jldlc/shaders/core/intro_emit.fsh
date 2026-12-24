#version 330

uniform sampler2D GlyphSampler;
uniform sampler2D SMapSampler;

#jldlc_include "intro_block.glsl"
#jldlc_include "intro_ink.glsl"

in vec2 texCoord;
out vec4 fragColor;

vec3 emission(vec2 px) {
    vec2 q = sigUv(px);
    if (!inside(q)) {
        return vec3(0.0);
    }
    float a = texture(GlyphSampler, q).r;
    if (a <= 0.002) {
        return vec3(0.0);
    }
    Ink k = inkAt(px, a, q);
    vec3 tint = palette(k.u);
    float base = k.ink * k.vis * Clock.y * (1.0 - 0.75 * k.dim);
    float heat = max(k.hot, k.shine) * k.vis;
    float load = (k.fill * 0.5 + k.front * 1.7 + k.flow * 0.95) * k.vis;
    return a * (tint * (base * 0.6 + heat * 1.25 + k.band * 1.15 + load)
        + vec3(1.0, 0.95, 0.98) * (base * 0.16 + heat * 0.3 + k.front * k.vis * 0.55));
}

void main() {
    vec2 px = texCoord * Screen.xy;
    vec3 c = emission(px + vec2(-0.5, -0.5)) + emission(px + vec2(0.5, -0.5))
        + emission(px + vec2(-0.5, 0.5)) + emission(px + vec2(0.5, 0.5));
    fragColor = vec4(c * 0.25, 1.0);
}
