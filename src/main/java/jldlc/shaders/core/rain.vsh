#version 330

uniform sampler2D HeightSampler;

layout(std140) uniform Projection {
    mat4 ProjMat;
};

#jldlc_include "storm_block.glsl"

out vec2 uv;
flat out vec4 tint;
flat out vec4 shape;

const vec2 CORNERS[6] = vec2[](vec2(-1.0, -1.0), vec2(1.0, -1.0), vec2(1.0, 1.0), vec2(-1.0, -1.0), vec2(1.0, 1.0),
    vec2(-1.0, 1.0));

uint mixBits(uint x) {
    x ^= x >> 16;
    x *= 0x7feb352dU;
    x ^= x >> 15;
    x *= 0x846ca68bU;
    x ^= x >> 16;
    return x;
}

vec4 hash4(uint i, uint seed) {
    uint h = mixBits(i * 0x9E3779B9U ^ seed);
    uint g = mixBits(h ^ 0x68E31DA4U);
    return vec4(uvec4(h & 0xFFFFU, h >> 16, g & 0xFFFFU, g >> 16)) / 65535.0;
}

bool column(vec2 xz, out vec4 hm) {
    hm = vec4(0.0);
    if (Height.w < 0.5) {
        return false;
    }
    ivec2 col = ivec2(floor(xz)) - ivec2(Height.xy);
    if (col.x < 0 || col.y < 0 || col.x >= int(Height.z) || col.y >= int(Height.z)) {
        return false;
    }
    hm = texelFetch(HeightSampler, col, 0);
    return true;
}

float topOf(vec4 hm) {
    return floor(hm.r * 255.0 + 0.5) + floor(hm.g * 255.0 + 0.5) * 256.0 - 64.0 - CamBlock.y;
}

void cull() {
    gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
    uv = vec2(0.0);
    tint = vec4(0.0);
    shape = vec4(0.0);
}

vec3 dropLight() {
    vec3 day = vec3(0.62, 0.66, 0.72);
    vec3 night = mix(vec3(0.09, 0.105, 0.14), vec3(0.3, 0.33, 0.38), Light.y);
    vec3 c = mix(night, day, Light.x);
    return c + vec3(0.78, 0.83, 1.0) * min(FlashInfo.x * 0.9 + FlashInfo.z * 0.6, 0.35);
}

void main() {
    int id = gl_VertexID / 6;
    vec2 corner = CORNERS[gl_VertexID - id * 6];
    int nearCount = int(Counts.x + 0.5);
    int farCount = int(Counts.y + 0.5);
    vec3 cam = vec3(Drift.y, CamBlock.y + CamFrac.y, Drift.w);
    if (id < nearCount + farCount) {
        bool far = id >= nearCount;
        uint pid = uint(far ? id - nearCount : id);
        uint seed = far ? 0x632BE5ABU : 0x1B873593U;
        vec4 a = hash4(pid, seed);
        vec4 b = hash4(pid, seed ^ 0x85EBCA6BU);
        float box = far ? 48.0 : 22.0;
        float k = (7.0 + floor(b.x * 2.999)) / 8.0;
        float fall = Wind.y * k;
        vec3 pos = a.xyz * box + vec3(Drift.x, -Wind.x * k, Drift.z);
        vec3 rel = mod(pos - cam + 0.5 * box, box) - 0.5 * box;
        float dist = length(rel);
        float fade = far
            ? smoothstep(9.0, 11.0, dist) * (1.0 - smoothstep(20.0, 23.5, dist))
            : smoothstep(1.3, 3.0, dist) * (1.0 - smoothstep(8.5, 10.8, dist));
        vec3 local = CamFrac.xyz + rel;
        vec4 hm;
        if (column(local.xz, hm) && local.y < topOf(hm) + 0.05) {
            fade = 0.0;
        }
        vec3 v = mat3(View) * rel;
        float depth = -v.z;
        if (fade < 0.004 || depth < 0.1) {
            cull();
            return;
        }
        vec3 velW = vec3(Wind.z, -fall, Wind.w);
        float ppu0 = ProjMat[1][1] * Target.y * 0.5 / max(depth, 0.1);
        float len = min(length(velW) * (far ? 0.065 : 0.044), 80.0 * Target.y / 1080.0 / ppu0);
        vec3 axis = normalize(mat3(View) * velW);
        vec3 side = cross(axis, normalize(v));
        float sl = length(side);
        side = sl > 1.0e-3 ? side / sl : vec3(1.0, 0.0, 0.0);
        float ppu = ProjMat[1][1] * Target.y * 0.5 / depth;
        float width = (far ? 0.009 : 0.0045) + 0.003 * b.y;
        float qpx = clamp(width * ppu, 0.85, 2.2);
        float q = qpx / ppu;
        float coverage = min(1.0, width * ppu / qpx);
        vec3 offset = side * corner.x * q * 1.5 + axis * corner.y * (len * 0.5 + q);
        gl_Position = ProjMat * vec4(v + offset, 1.0);
        uv = vec2(corner.x * 1.5, corner.y);
        float alpha = (far ? 0.24 : 0.28) * (0.6 + 0.4 * b.z) * coverage * fade * (0.55 + 0.45 * CamFrac.w);
        tint = vec4(dropLight() * (0.85 + 0.3 * b.w), alpha);
        shape = vec4(0.0, len * 0.5 / (len * 0.5 + q), q * ppu, b.w);
        return;
    }
    uint sid = uint(id - nearCount - farCount);
    vec4 h = hash4(sid, 0x2545F491U);
    float period = 0.45 + 0.6 * h.x;
    float tt = CamBlock.w / period + h.y;
    float cyc = floor(tt);
    float life = 0.13 / period;
    float ph = fract(tt);
    if (ph > life) {
        cull();
        return;
    }
    float phase = ph / life;
    vec4 r = hash4(sid * 7919U + uint(mod(cyc, 65536.0)), 0x9E3779B9U);
    float box = 26.0;
    vec3 rel;
    rel.xz = mod(r.xy * box - cam.xz + 0.5 * box, box) - 0.5 * box;
    vec2 lxz = CamFrac.xz + rel.xz;
    vec4 hm;
    if (!column(lxz, hm)) {
        cull();
        return;
    }
    float top = topOf(hm);
    bool water = hm.b > 0.5;
    rel.y = top - CamFrac.y + (water ? -0.1 : 0.0);
    float dist = length(rel);
    float fade = smoothstep(0.6, 1.2, dist) * (1.0 - smoothstep(9.0, 13.0, dist));
    if (fade < 0.004) {
        cull();
        return;
    }
    vec2 toCam = -rel.xz / max(length(rel.xz), 1.0e-3);
    vec3 right = vec3(-toCam.y, 0.0, toCam.x);
    float size = (water ? 0.14 : 0.065) + 0.035 * r.z;
    float tall = water ? size * 0.5 : size * 1.3;
    vec3 world = rel + right * corner.x * size + vec3(0.0, (corner.y * 0.5 + 0.5) * tall, 0.0)
        + vec3(toCam.x, 0.0, toCam.y) * 0.06;
    vec3 v = mat3(View) * world;
    float depth = -v.z;
    if (depth < 0.1) {
        cull();
        return;
    }
    gl_Position = ProjMat * vec4(v, 1.0);
    uv = vec2(corner.x, corner.y * 0.5 + 0.5);
    float ppu = ProjMat[1][1] * Target.y * 0.5 / depth;
    tint = vec4(dropLight() * 1.1, (water ? 0.42 : 0.3) * fade * (0.5 + 0.5 * CamFrac.w));
    shape = vec4(water ? 2.0 : 1.0, phase, size * ppu, r.w);
}
