#version 330

in vec2 uv;
flat in vec4 tint;
flat in vec4 shape;

out vec4 fragColor;

float sq(float x) {
    return x * x;
}

float hash1(float n) {
    return fract(sin(n * 127.1 + 311.7) * 43758.5453);
}

void main() {
    int kind = int(shape.x + 0.5);
    float a;
    vec3 col = tint.rgb;
    if (kind == 0) {
        float across = exp(-uv.x * uv.x * 2.2);
        float y = abs(uv.y);
        float along = 1.0 - smoothstep(shape.y * 0.35, 1.0, y);
        float head = smoothstep(-1.0, 0.6, -uv.y);
        a = across * along * mix(0.7, 1.0, head);
        col *= 0.9 + 0.2 * across;
    } else if (kind == 1) {
        float ph = shape.y;
        float aa = 1.5 / max(shape.z, 1.0);
        float drops = 0.0;
        for (int i = 0; i < 6; i++) {
            float fi = float(i);
            float r1 = hash1(shape.w * 61.0 + fi);
            float r2 = hash1(shape.w * 17.0 + fi * 3.1);
            float side = (fi / 5.0) * 2.0 - 1.0;
            float spread = (0.3 + 0.7 * ph) * (0.6 + 0.4 * r1);
            vec2 c = vec2(side * spread * 0.85, 4.0 * ph * (1.0 - ph) * (0.35 + 0.55 * r2) + 0.06);
            float rad = (0.07 + 0.04 * r2) * (1.0 - 0.45 * ph);
            vec2 d = (uv - c) / vec2(1.0, 1.4);
            drops = max(drops, 1.0 - smoothstep(rad - aa, rad + aa, length(d)));
        }
        float crown = exp(-sq((abs(uv.x) - (0.2 + 0.45 * ph)) / 0.08)) * exp(-sq((uv.y - 0.12 - 0.2 * ph) / 0.12))
            * (1.0 - ph);
        float ring = exp(-sq((abs(uv.x) - (0.15 + 0.8 * ph)) / 0.07)) * exp(-sq(uv.y / 0.06)) * (1.0 - ph);
        a = max(max(drops * (1.0 - ph * 0.6), crown * 0.8), ring * 0.7);
    } else {
        float ph = shape.y;
        float r = abs(uv.x);
        float ring = exp(-sq((r - (0.1 + 0.85 * ph)) / 0.06)) * exp(-sq(uv.y / 0.12)) * (1.0 - ph);
        float jet = exp(-sq(uv.x / 0.06)) * (1.0 - smoothstep(0.0, 0.9 * sin(ph * 3.1416) + 0.02, uv.y)) * (1.0 - ph);
        a = max(ring, jet * 0.8);
    }
    a = clamp(a, 0.0, 1.0) * tint.a;
    if (a < 0.002) {
        discard;
    }
    fragColor = vec4(col * a, a * 0.75);
}
