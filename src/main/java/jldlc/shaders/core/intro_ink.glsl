struct Ink {
    float alpha;
    float ink;
    float hot;
    float shine;
    float band;
    float vis;
    float u;
    float fill;
    float front;
    float flow;
    float dim;
};

Ink inkAt(vec2 px, float alpha, vec2 q) {
    Ink k = Ink(alpha, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 0.0);
    vec4 m = texture(SMapSampler, q);
    float s = (floor(m.g * 255.0 + 0.5) * 256.0 + floor(m.b * 255.0 + 0.5)) / 65535.0 * Sig.z;
    float sx = q.x * Sig.w;
    k.u = (sx - Box.x) / (Box.y - Box.x);
    if (Pen.x >= 0.0) {
        k.ink = pow(clamp((Pen.x - s) / Pen.y, 0.0, 1.0), 1.3);
        if (Pen.w > 0.0 && s <= Pen.x) {
            k.hot = pow(clamp(1.0 - (Pen.x - s) / Pen.z, 0.0, 1.0), 1.7) * Pen.w;
        }
    }
    if (Shine.z > 0.0) {
        float g = (s - (Shine.x - Shine.y)) / Shine.y;
        if (g > 0.0 && g < 1.0) {
            float b = sin(3.14159265 * g);
            k.shine = b * b * Shine.z;
        }
    }
    if (Load.y > 0.0 && s >= Stream.x) {
        float w = Sig.x;
        float dp = (sx - Load.z) / (0.32 * w);
        float pulse = exp(-dp * dp);
        if (Load.w > 1.5) {
            float df = (sx - Load.x) / (0.045 * w);
            k.fill = 1.0 - smoothstep(Load.x - 0.025 * w, Load.x + 0.025 * w, sx);
            k.front = exp(-df * df);
            k.flow = pulse * k.fill;
        } else {
            k.flow = pulse;
        }
        k.dim = Load.y * (1.0 - k.fill);
        k.fill *= Load.y;
        k.front *= Load.y;
        k.flow *= Load.y;
    }
    if (Dis.w > 0.0) {
        k.vis = smoothstep(Dis.x - Dis.y, Dis.x + Dis.y, sx);
        float b = clamp(1.0 - abs(sx - Dis.x) / Dis.z, 0.0, 1.0);
        k.band = b * b * (3.0 - 2.0 * b);
    }
    return k;
}

vec2 sigUv(vec2 px) {
    return (px - Rect.xy) / Rect.zw;
}

bool inside(vec2 q) {
    return q.x > 0.0 && q.y > 0.0 && q.x < 1.0 && q.y < 1.0;
}
