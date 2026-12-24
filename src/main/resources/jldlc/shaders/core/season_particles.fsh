#version 330

in vec2 uv;
flat in vec4 tint;
flat in vec4 shape;

out vec4 fragColor;

float segment(vec2 p, vec2 a, vec2 b) {
    vec2 pa = p - a;
    vec2 ba = b - a;
    float h = clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0);
    return length(pa - ba * h);
}

float crystal(vec2 p, float spin) {
    float r = length(p);
    float sector = 1.0471976;
    float ang = atan(p.y, p.x) + spin;
    float m = mod(ang + sector * 0.5, sector) - sector * 0.5;
    vec2 q = r * vec2(cos(m), abs(sin(m)));
    float d = segment(q, vec2(0.0), vec2(0.9, 0.0)) - 0.075;
    d = min(d, segment(q, vec2(0.4, 0.0), vec2(0.58, 0.3)) - 0.055);
    d = min(d, segment(q, vec2(0.64, 0.0), vec2(0.76, 0.2)) - 0.045);
    d = min(d, r - 0.2);
    return d;
}

float petal(vec2 s) {
    float a = 1.0 - length(s / vec2(1.0, 0.62));
    return min(a, length(s - vec2(1.0, 0.0)) - 0.28);
}

float leaf(vec2 s) {
    vec2 e = s / vec2(1.0, 0.55);
    return 1.0 - length(vec2(e.x, e.y / max(0.12, 1.0 - 0.6 * abs(e.x))));
}

void main() {
    int kind = int(shape.x + 0.5);
    float variant = shape.y;
    float aa = 1.2 / max(shape.z, 0.5);
    float r = length(uv);
    float a;
    vec3 col = tint.rgb;
    bool additive = false;
    if (kind == 0) {
        float soft = shape.w;
        float blur = aa + soft * 0.55;
        float ang = atan(uv.y, uv.x);
        float lump = 1.0 - 0.1 * (0.5 + 0.5 * sin(ang * 5.0 + variant * 40.0)) - 0.06 * (0.5 + 0.5 * sin(ang * 3.0 - variant * 17.0));
        float disc = 1.0 - smoothstep(lump - blur, lump + aa, r);
        if (variant < 0.4 && shape.z > 7.0 && soft < 0.5) {
            float d = crystal(uv, variant * 20.0);
            float star = 1.0 - smoothstep(-aa, aa, d);
            float k = smoothstep(7.0, 12.0, shape.z) * (1.0 - soft * 2.0);
            a = mix(disc, max(star, disc * 0.25), k);
        } else {
            a = disc;
        }
        float lit = smoothstep(-0.9, 0.8, uv.y + uv.x * 0.25);
        vec3 shade = mix(vec3(0.7, 0.77, 0.9), vec3(1.03), lit);
        col *= mix(vec3(0.9, 0.92, 0.97), shade, smoothstep(2.0, 5.0, shape.z)) * (0.9 + 0.15 * (1.0 - r * r));
    } else if (kind == 1) {
        a = smoothstep(-aa, aa, petal(uv));
        col *= 0.9 + 0.12 * uv.x;
    } else if (kind == 2) {
        a = exp(-r * r * 3.5) * 0.9;
        additive = true;
    } else if (kind == 3) {
        a = exp(-r * r * 60.0) * 1.4 + exp(-r * r * 6.0) * 0.35;
        additive = true;
    } else {
        a = smoothstep(-aa, aa, leaf(uv));
        float rib = (1.0 - smoothstep(0.0, 0.05 + aa, abs(uv.y))) * step(abs(uv.x), 0.8);
        col *= (1.0 - 0.25 * rib) * (0.9 + 0.12 * uv.x);
    }
    a = clamp(a, 0.0, 1.0) * tint.a;
    if (a < 0.002) {
        discard;
    }
    fragColor = vec4(col * a, additive ? 0.0 : kind == 0 ? a * 0.82 : a);
}
