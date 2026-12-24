#version 330

uniform sampler2D SceneSampler;

#jldlc_include "storm_block.glsl"

out vec4 fragColor;

void main() {
    vec2 uv = gl_FragCoord.xy * Target.zw;
    float aspect = Target.x * Target.w;
    vec3 base = textureLod(SceneSampler, uv, 0.0).rgb;
    vec3 col = base;
    float touched = 0.0;
    int count = int(Grade.z + 0.5);
    for (int i = 0; i < 16; i++) {
        if (i >= count) {
            break;
        }
        vec4 d = Drops[i];
        if (d.w <= 0.001) {
            continue;
        }
        vec2 o = (uv - d.xy) * vec2(aspect, 1.0);
        float stretch = 1.0 + 0.35 * step(0.0, o.y);
        vec2 e = vec2(o.x, o.y / stretch) / d.z;
        float l = length(e);
        float trail = 0.0;
        if (abs(o.x) < d.z * 0.35 && o.y > 0.0 && o.y < d.z * 7.0) {
            trail = (1.0 - smoothstep(0.0, d.z * 0.35, abs(o.x))) * (1.0 - o.y / (d.z * 7.0)) * 0.35;
        }
        if (l >= 1.0 && trail <= 0.0) {
            continue;
        }
        float mask = (1.0 - smoothstep(0.55, 1.0, l)) * d.w;
        float h = sqrt(max(1.0 - l * l, 0.0));
        vec2 bend = -e * (0.5 + 0.5 * h) * d.z / vec2(aspect, 1.0);
        vec2 at = clamp(d.xy + bend * 2.0, 0.001, 0.999);
        vec2 px = Target.zw * (2.0 + 6.0 * d.z);
        vec3 seen = vec3(0.0);
        for (int k = 0; k < 8; k++) {
            float a = float(k) * 0.7853982;
            seen += textureLod(SceneSampler, clamp(at + vec2(cos(a), sin(a)) * px, 0.001, 0.999), 0.0).rgb;
        }
        seen = (seen / 8.0) * 1.05 + 0.02;
        float rim = smoothstep(0.6, 0.92, l) * (1.0 - smoothstep(0.92, 1.0, l));
        seen *= 1.0 - 0.3 * rim * step(0.0, e.y);
        seen += vec3(0.8, 0.86, 0.96) * rim * step(e.y, 0.0) * 0.1;
        vec2 hl = e - vec2(-0.25, 0.3);
        seen += vec3(0.85, 0.9, 1.0) * exp(-dot(hl, hl) * 8.0) * 0.08;
        float band = (l - 0.86) / 0.07;
        seen += vec3(0.8, 0.86, 0.95) * exp(-band * band) * step(e.y, -0.2) * 0.12;
        col = mix(col, seen, mask);
        if (trail > 0.0) {
            vec3 wet = textureLod(SceneSampler, clamp(uv + vec2(0.0, 0.002), 0.001, 0.999), 0.0).rgb * 1.06;
            col = mix(col, wet, trail * d.w);
        }
        touched = max(touched, max(mask, trail * d.w));
    }
    if (touched <= 0.0) {
        discard;
    }
    fragColor = vec4(col, 1.0);
}
