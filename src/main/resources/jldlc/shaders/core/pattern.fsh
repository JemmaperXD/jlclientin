#version 330

// jldlc animated patterns for world shapes drawn on the HUD (see pattern.vsh for the packing).
// FACE: uv 0..1 over a block face, the pattern fills it and its edges glow (BlockOutline).
// DISC: uv 0..1 over a square lying on the ground, the shader draws a ring and what's inside it
//       (JumpCircles); param = how far the circle is through its life (0..1).
// Everything is a handful of noise lookups per pixel, and only where the shape is on screen.

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

in vec4 vColor;
in vec2 vUvq;
in float vQ;
flat in int vPattern;
flat in int vFlags;
flat in vec4 vColor2;
flat in float vTime;

out vec4 fragColor;

const int COSMOS = 0;
const int WINTER = 1;
const int LAVA = 2;
const int AURORA = 3;
const int OCEAN = 4;
const int NEON = 5;
const int SAKURA = 6;
const int PLAIN = 7;

const int FACE = 1;
const int DISC = 2;

const float TAU = 6.2831853;

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

vec2 hash22(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973));
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.xx + p3.yz) * p3.zy);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1.0, 0.0)), u.x),
               mix(hash12(i + vec2(0.0, 1.0)), hash12(i + vec2(1.0, 1.0)), u.x), u.y);
}

float fbm(vec2 p) {
    float v = 0.0;
    float a = 0.5;
    mat2 m = mat2(1.6, 1.2, -1.2, 1.6);
    for (int i = 0; i < 4; i++) {
        v += a * noise(p);
        p = m * p;
        a *= 0.5;
    }
    return v;
}

// x = distance to the nearest cell point, y = distance to the cell's edge (F2 - F1)
vec2 voronoi(vec2 p, float t) {
    vec2 n = floor(p);
    vec2 f = fract(p);
    float d1 = 8.0;
    float d2 = 8.0;
    for (int j = -1; j <= 1; j++) {
        for (int i = -1; i <= 1; i++) {
            vec2 g = vec2(float(i), float(j));
            vec2 o = 0.5 + 0.5 * sin(t + TAU * hash22(n + g));
            vec2 r = g + o - f;
            float d = dot(r, r);
            if (d < d1) {
                d2 = d1;
                d1 = d;
            } else if (d < d2) {
                d2 = d;
            }
        }
    }
    return vec2(sqrt(d1), sqrt(d2) - sqrt(d1));
}

// small twinkling points, one per grid cell at most
float stars(vec2 p, float scale, float density, float t) {
    vec2 g = p * scale;
    vec2 id = floor(g);
    float h = hash12(id);
    if (h > density) {
        return 0.0;
    }
    vec2 o = (hash22(id + 7.0) - 0.5) * 0.6;
    float d = length(fract(g) - 0.5 - o);
    float tw = 0.55 + 0.45 * sin(t * (2.0 + 4.0 * h / density) + h * 40.0);
    return smoothstep(0.13, 0.0, d) * tw;
}

// a shooting star crossing now and then
float meteor(vec2 p, float t, float seed) {
    float cycle = t * 0.22 + seed;
    float k = fract(cycle);
    if (k > 0.3) {
        return 0.0;
    }
    float id = floor(cycle);
    vec2 dir = normalize(vec2(0.65, -1.0));
    vec2 start = vec2(hash12(vec2(id, seed)) * 2.0 - 0.6, 2.4);
    vec2 head = start + dir * (k / 0.3) * 3.2;
    vec2 d = p - head;
    float along = dot(d, -dir);
    float across = abs(d.x * dir.y - d.y * dir.x);
    if (along < 0.0 || along > 0.7) {
        return 0.0;
    }
    return smoothstep(0.035, 0.0, across) * (1.0 - along / 0.7) * smoothstep(0.3, 0.2, k);
}

vec3 lavaRamp(float h) {
    vec3 c0 = vec3(0.05, 0.01, 0.0);
    vec3 c1 = vec3(0.55, 0.04, 0.0);
    vec3 c2 = vec3(1.0, 0.36, 0.02);
    vec3 c3 = vec3(1.0, 0.88, 0.42);
    if (h < 0.33) {
        return mix(c0, c1, h / 0.33);
    }
    if (h < 0.66) {
        return mix(c1, c2, (h - 0.33) / 0.33);
    }
    return mix(c2, c3, clamp((h - 0.66) / 0.34, 0.0, 1.0));
}

// ---------------------------------------------------------------- patterns (rgb, alpha)

vec4 cosmos(vec2 p, float t, vec3 c1, vec3 c2) {
    vec2 q = vec2(fbm(p * 1.5 + vec2(0.0, t * 0.06)), fbm(p * 1.5 + vec2(5.2, 1.3) - t * 0.05));
    float n = fbm(p * 1.8 + 2.2 * q + t * 0.03);
    vec3 deep = c1 * 0.10 + vec3(0.012, 0.0, 0.03);
    vec3 col = mix(deep, c1 * 0.95, smoothstep(0.32, 0.88, n));
    col += c2 * pow(clamp(q.y * 1.35 - 0.3, 0.0, 1.0), 3.0) * 0.95;
    col += vec3(1.0) * stars(p + 3.1, 9.0, 0.09, t) * 1.3;
    col += mix(c2, vec3(1.0), 0.5) * stars(p + 1.7, 21.0, 0.13, t * 1.3) * 0.75;
    col += mix(c2, vec3(1.0), 0.6) * (meteor(p, t, 0.0) + meteor(p, t, 0.53));
    return vec4(col, 0.9);
}

vec4 winter(vec2 p, float t) {
    vec3 deep = vec3(0.07, 0.2, 0.42);
    vec3 ice = vec3(0.55, 0.82, 1.0);
    vec3 white = vec3(0.93, 0.98, 1.0);
    float n = fbm(p * 2.2 + vec2(t * 0.03, 0.0));
    vec3 col = mix(deep, ice, n);
    float veins = smoothstep(0.075, 0.0, voronoi(p * 3.0, t * 0.08).y);
    float fine = smoothstep(0.05, 0.0, voronoi(p * 7.0 + 3.0, 0.0).y) * 0.55;
    col = mix(col, white, clamp(veins * 0.85 + fine * 0.6, 0.0, 1.0));
    col += white * stars(p, 13.0, 0.12, t * 2.2) * 1.4;
    return vec4(col, 0.6 + 0.35 * veins);
}

vec4 lava(vec2 p, float t) {
    vec2 flow = vec2(fbm(p * 1.4 + t * 0.12), fbm(p * 1.4 - t * 0.1 + 4.0));
    float heat = fbm(p * 2.0 + flow * 1.8 + vec2(0.0, -t * 0.25));
    vec2 v = voronoi(p * 2.6 + flow * 0.6, t * 0.35);
    float cracks = smoothstep(0.15, 0.0, v.y);
    float h = clamp(heat * 1.25 + cracks * 0.75 - 0.28, 0.0, 1.0);
    vec3 col = lavaRamp(h) * (0.85 + 0.15 * sin(t * 3.0 + heat * 6.0));
    return vec4(col * 1.15, 0.72 + 0.25 * h);
}

vec4 aurora(vec2 p, float t) {
    vec3 sky = vec3(0.01, 0.045, 0.1);
    float warp = fbm(vec2(p.x * 1.2, t * 0.15)) * 2.5;
    float curtain = 0.0;
    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float band = sin(p.x * (2.2 + fi * 1.3) + warp * (1.2 + fi * 0.4) + t * (0.5 + 0.25 * fi) + fi * 2.1);
        curtain += smoothstep(0.05, 1.0, band) * (0.85 - fi * 0.2);
    }
    // vertical rays running down the curtains
    curtain *= 0.45 + 0.75 * fbm(vec2(p.x * 7.0, p.y * 0.5 - t * 0.35));
    float v = 0.5 + 0.5 * sin(p.y * 1.7 + t * 0.2);
    vec3 tint = mix(vec3(0.15, 1.0, 0.6), vec3(0.65, 0.35, 1.0), v);
    vec3 col = sky + curtain * tint * 1.7 + vec3(0.9) * stars(p, 16.0, 0.08, t) * 0.8;
    return vec4(col, 0.6 + 0.38 * clamp(curtain, 0.0, 1.0));
}

vec4 ocean(vec2 p, float t) {
    vec2 q = p * 2.6;
    float a = smoothstep(0.12, 0.0, voronoi(q + vec2(t * 0.25, t * 0.1), t * 0.7).y);
    float b = smoothstep(0.1, 0.0, voronoi(q * 1.3 - vec2(t * 0.15, -t * 0.2), t * 0.5 + 2.0).y);
    float caust = a + b * 0.6;
    vec3 col = mix(vec3(0.0, 0.14, 0.3), vec3(0.0, 0.42, 0.58), fbm(p * 1.5 + t * 0.05));
    col += vec3(0.55, 0.95, 1.0) * caust;
    return vec4(col, 0.62 + 0.3 * clamp(caust, 0.0, 1.0));
}

vec4 neon(vec2 p, float t, vec3 c1, vec3 c2) {
    float g = 0.5 + 0.5 * sin((p.x + p.y) * 2.0 - t * 1.6);
    vec3 tone = mix(c1, c2, g);
    vec2 gp = abs(fract(p * 4.0) - 0.5);
    float grid = smoothstep(0.46, 0.5, max(gp.x, gp.y));
    vec3 col = tone * (0.3 + grid * 0.7);
    return vec4(col, 0.28 + grid * 0.45);
}

vec4 sakura(vec2 p, float t) {
    vec3 base = mix(vec3(1.0, 0.7, 0.82), vec3(1.0, 0.9, 0.95), fbm(p * 2.0 + t * 0.05));
    float petal = 0.0;
    for (int layer = 0; layer < 2; layer++) {
        float fl = float(layer);
        vec2 q = p * (3.2 + fl * 1.3) + vec2(t * 0.3, -t * 0.45) * (1.0 + fl * 0.35) + fl * 11.0;
        vec2 id = floor(q);
        float h = hash12(id + fl * 13.0);
        if (h < 0.6) {
            vec2 d = fract(q) - 0.5 - (hash22(id) - 0.5) * 0.45;
            float a = h * TAU + t * (0.5 + h);
            d = mat2(cos(a), -sin(a), sin(a), cos(a)) * d;
            petal = max(petal, smoothstep(0.17, 0.1, length(d * vec2(1.0, 1.9))));
        }
    }
    vec3 col = mix(base * 0.85, vec3(1.0, 0.5, 0.7), petal);
    return vec4(col, 0.4 + 0.5 * petal);
}

vec4 plain(vec2 p, float t, vec3 c1, vec3 c2) {
    float g = 0.5 + 0.5 * sin((p.x - p.y) * 1.3 + t * 0.8);
    return vec4(mix(c1, c2, g), 0.35);
}

vec4 fill(int pattern, vec2 p, float t, vec3 c1, vec3 c2) {
    if (pattern == COSMOS) {
        return cosmos(p, t, c1, c2);
    }
    if (pattern == WINTER) {
        return winter(p, t);
    }
    if (pattern == LAVA) {
        return lava(p, t);
    }
    if (pattern == AURORA) {
        return aurora(p, t);
    }
    if (pattern == OCEAN) {
        return ocean(p, t);
    }
    if (pattern == NEON) {
        return neon(p, t, c1, c2);
    }
    if (pattern == SAKURA) {
        return sakura(p, t);
    }
    return plain(p, t, c1, c2);
}

// colour of the glowing edge / ring of each pattern
vec3 edgeColor(int pattern, vec3 c1, vec3 c2) {
    if (pattern == WINTER) {
        return vec3(0.78, 0.93, 1.0);
    }
    if (pattern == LAVA) {
        return vec3(1.0, 0.55, 0.12);
    }
    if (pattern == AURORA) {
        return vec3(0.35, 1.0, 0.7);
    }
    if (pattern == OCEAN) {
        return vec3(0.4, 0.9, 1.0);
    }
    if (pattern == SAKURA) {
        return vec3(1.0, 0.72, 0.84);
    }
    if (pattern == COSMOS) {
        return mix(c1, vec3(1.0), 0.35);
    }
    return c1;
}

// a six-armed snowflake in the unit disc (1 on the lines)
float snowflake(vec2 d, float size) {
    float r = length(d) / size;
    if (r > 1.0) {
        return 0.0;
    }
    float a = atan(d.y, d.x);
    float sector = TAU / 6.0;
    a = mod(a + sector * 0.5, sector) - sector * 0.5;
    vec2 q = vec2(cos(a), abs(sin(a))) * r;
    float line = abs(q.y) + max(q.x - 0.95, 0.0);
    for (int k = 1; k <= 3; k++) {
        float x0 = 0.22 + 0.2 * float(k);
        float len = 0.3 - 0.07 * float(k);
        vec2 dir = vec2(0.5, 0.866);
        vec2 rel = q - vec2(x0, 0.0);
        float t = clamp(dot(rel, dir), 0.0, len);
        line = min(line, length(rel - dir * t));
    }
    return smoothstep(0.035, 0.0, line);
}

void main() {
    float q = max(vQ, 1.0e-6);
    vec2 uv = vUvq / q;
    float t = vTime;
    vec3 c1 = vColor.rgb;
    vec3 c2 = vColor2.rgb;
    float param = vColor2.a;
    vec3 edge = edgeColor(vPattern, c1, c2);
    vec4 color;

    if ((vFlags & DISC) != 0) {
        vec2 d = uv * 2.0 - 1.0;
        float r = length(d);
        if (r > 1.0) {
            discard;
        }
        float R = 0.8;
        float w = 0.055 + 0.03 * param;
        float ring = exp(-pow((r - R) / w, 2.0));
        float halo = exp(-pow((r - R) / (w * 3.2), 2.0)) * 0.45;
        float inner = smoothstep(R, R * 0.2, r) * (0.55 - 0.35 * param);
        vec4 f = fill(vPattern, d * 1.4 + 3.0, t, c1, c2);
        float cover = inner * f.a;
        vec3 col = f.rgb;
        if (vPattern == WINTER) {
            float flake = snowflake(d, R * 0.75) * (1.0 - 0.6 * param);
            col = mix(col, vec3(0.95, 0.99, 1.0), flake);
            cover = max(cover, flake * 0.9);
            // frost spikes growing inwards from the ring
            float a = atan(d.y, d.x);
            float spikes = pow(abs(cos(a * 12.0 + noise(vec2(a * 3.0, 1.0)) * 2.0)), 18.0);
            float reach = R - (0.12 + 0.2 * noise(vec2(a * 6.0, 7.0))) * smoothstep(0.0, 0.4, param + 0.25);
            float spike = spikes * smoothstep(reach, R, r) * step(r, R);
            col = mix(col, vec3(0.85, 0.95, 1.0), spike);
            cover = max(cover, spike * 0.8);
        } else if (vPattern == OCEAN) {
            float waves = 0.0;
            for (int i = 0; i < 3; i++) {
                float rr = R * (1.0 - 0.28 * float(i)) * (0.6 + 0.4 * param + 0.08 * float(i));
                waves += exp(-pow((r - rr) / 0.035, 2.0)) * (1.0 - 0.3 * float(i));
            }
            cover = max(cover, waves * 0.7);
            col = mix(col, vec3(0.7, 0.97, 1.0), clamp(waves, 0.0, 1.0));
        } else if (vPattern == LAVA) {
            cover *= 1.2;
        }
        col = mix(col, edge, clamp(ring * 1.1, 0.0, 1.0));
        col += edge * halo * 0.6;
        float a = clamp(max(cover, max(ring, halo)), 0.0, 1.0);
        color = vec4(col, a);
    } else {
        vec2 e2 = min(uv, 1.0 - uv);
        float e = clamp(min(e2.x, e2.y), 0.0, 0.5);
        float rim = exp(-e * 24.0) + 0.35 * exp(-e * 6.0);
        vec4 f = fill(vPattern, uv * 2.0 + 5.0, t, c1, c2);
        vec3 col = f.rgb + edge * rim * 0.9;
        color = vec4(col, clamp(max(f.a, rim), 0.0, 1.0));
    }

    color.a *= vColor.a;
    if (color.a <= 0.003) {
        discard;
    }
    fragColor = color * ColorModulator;
}
