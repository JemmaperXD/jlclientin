#version 330

out vec4 fragColor;

uint mixBits(uint x) {
    x ^= x >> 16;
    x *= 0x7feb352dU;
    x ^= x >> 15;
    x *= 0x846ca68bU;
    x ^= x >> 16;
    return x;
}

vec3 hash3(ivec3 c, uint salt) {
    uint h = mixBits(uint(c.x) * 73856093U ^ uint(c.y) * 19349663U ^ uint(c.z) * 83492791U ^ salt * 2654435761U);
    uint h2 = mixBits(h ^ 0x9E3779B9U);
    return vec3(float(h & 0xFFFFU), float(h >> 16), float(h2 & 0xFFFFU)) / 65535.0;
}

ivec3 wrapCell(ivec3 c, int freq) {
    return c - freq * ivec3(floor(vec3(c) / float(freq)));
}

float worley(vec3 p, int freq) {
    vec3 q = p * float(freq);
    ivec3 cell = ivec3(floor(q));
    vec3 f = q - vec3(cell);
    float best = 9.0;
    for (int z = -1; z <= 1; z++) {
        for (int y = -1; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) {
                ivec3 o = ivec3(x, y, z);
                vec3 d = vec3(o) + hash3(wrapCell(cell + o, freq), uint(freq)) - f;
                best = min(best, dot(d, d));
            }
        }
    }
    return clamp(1.0 - sqrt(best), 0.0, 1.0);
}

vec3 grad(ivec3 c, int freq) {
    vec3 h = hash3(wrapCell(c, freq), uint(freq) + 911U) * 2.0 - 1.0;
    return normalize(h + vec3(1.0e-4));
}

float perlin(vec3 p, int freq) {
    vec3 q = p * float(freq);
    ivec3 i = ivec3(floor(q));
    vec3 f = q - vec3(i);
    vec3 u = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
    float n000 = dot(grad(i, freq), f);
    float n100 = dot(grad(i + ivec3(1, 0, 0), freq), f - vec3(1.0, 0.0, 0.0));
    float n010 = dot(grad(i + ivec3(0, 1, 0), freq), f - vec3(0.0, 1.0, 0.0));
    float n110 = dot(grad(i + ivec3(1, 1, 0), freq), f - vec3(1.0, 1.0, 0.0));
    float n001 = dot(grad(i + ivec3(0, 0, 1), freq), f - vec3(0.0, 0.0, 1.0));
    float n101 = dot(grad(i + ivec3(1, 0, 1), freq), f - vec3(1.0, 0.0, 1.0));
    float n011 = dot(grad(i + ivec3(0, 1, 1), freq), f - vec3(0.0, 1.0, 1.0));
    float n111 = dot(grad(i + ivec3(1, 1, 1), freq), f - vec3(1.0, 1.0, 1.0));
    return mix(mix(mix(n000, n100, u.x), mix(n010, n110, u.x), u.y),
        mix(mix(n001, n101, u.x), mix(n011, n111, u.x), u.y), u.z);
}

float worleyFbm(vec3 p, int freq) {
    return worley(p, freq) * 0.625 + worley(p, freq * 2) * 0.25 + worley(p, freq * 4) * 0.125;
}

float worley2(vec2 p, int freq, uint salt) {
    vec2 q = p * float(freq);
    ivec2 cell = ivec2(floor(q));
    vec2 f = q - vec2(cell);
    float best = 9.0;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            ivec2 o = ivec2(x, y);
            ivec3 c = wrapCell(ivec3(cell + o, 0), freq);
            vec2 d = vec2(o) + hash3(ivec3(c.xy, 0), salt).xy - f;
            best = min(best, dot(d, d));
        }
    }
    return sqrt(best);
}

float perlin2(vec2 p, int freq, uint salt) {
    vec2 q = p * float(freq);
    ivec2 i = ivec2(floor(q));
    vec2 f = q - vec2(i);
    vec2 u = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
    float r = 0.0;
    for (int y = 0; y <= 1; y++) {
        for (int x = 0; x <= 1; x++) {
            ivec2 o = ivec2(x, y);
            ivec3 c = wrapCell(ivec3(i + o, 0), freq);
            float a = hash3(ivec3(c.xy, 0), salt).x * 6.2831853;
            float n = dot(vec2(cos(a), sin(a)), f - vec2(o));
            r += n * (x == 1 ? u.x : 1.0 - u.x) * (y == 1 ? u.y : 1.0 - u.y);
        }
    }
    return r;
}

#ifdef WEATHER
void main() {
    vec2 p = gl_FragCoord.xy / 256.0;
    float blob = clamp(1.0 - worley2(p, 5, 101U) * 1.1, 0.0, 1.0);
    float small = clamp(1.0 - worley2(p, 16, 202U) * 1.15, 0.0, 1.0);
    float cluster = perlin2(p, 2, 303U) * 0.6 + perlin2(p, 4, 404U) * 0.3 + perlin2(p, 8, 505U) * 0.15;
    cluster = clamp(cluster * 1.4 + 0.5, 0.0, 1.0);
    float tall = clamp(perlin2(p, 6, 606U) * 1.6 + 0.5, 0.0, 1.0);
    fragColor = vec4(blob, cluster, tall, small);
}
#else
void main() {
    ivec2 px = ivec2(gl_FragCoord.xy);
    ivec2 tile = px / 66;
    ivec2 local = px - tile * 66 - 1;
    ivec2 voxel = (local + 64) % 64;
    int slice = tile.y * 8 + tile.x;
    vec3 p = (vec3(voxel, slice) + 0.5) / 64.0;

    float pf = perlin(p, 4) * 0.5 + perlin(p, 8) * 0.25 + perlin(p, 16) * 0.125;
    pf = clamp(pf * 0.9 + 0.5, 0.0, 1.0);
    float wf = worleyFbm(p, 4);
    float r = clamp((pf - (wf - 1.0)) / (2.0 - wf), 0.0, 1.0);
    r = clamp((r - 0.52) / 0.3, 0.0, 1.0);
    float g = wf;
    float b = worleyFbm(p, 8);
    float a = worleyFbm(p, 16);
    fragColor = vec4(r, g, b, a);
}
#endif
