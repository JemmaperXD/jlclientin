#version 330

uniform sampler2D HeightSampler;

layout(std140) uniform Projection {
    mat4 ProjMat;
};

layout(std140) uniform JldlcSeason {
    vec4 Target;
    mat4 InvView;
    mat4 View;
    vec4 CamBlock;
    vec4 CamFrac;
    vec4 Params;
    vec4 Light;
    vec4 SunDir;
    vec4 SunColor;
    vec4 Height;
    vec4 Wind;
    vec4 SkyTop;
    vec4 Counts;
    vec4 Winter;
    vec4 CloudA;
    vec4 CloudB;
    vec4 CloudC;
    vec4 PrintBound;
    vec4 Print[32];
    vec4 PrintDir[32];
};

out vec2 uv;
flat out vec4 tint;
flat out vec4 shape;

const int WINTER = 0;
const int SPRING = 1;
const int SUMMER = 2;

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

vec3 autumnColor(float t) {
    vec3 a = mix(vec3(0.96, 0.55, 0.16), vec3(0.84, 0.25, 0.13), smoothstep(0.0, 0.45, t));
    vec3 b = mix(vec3(0.98, 0.77, 0.25), vec3(0.60, 0.34, 0.17), smoothstep(0.55, 1.0, t));
    return mix(a, b, step(0.5, t));
}

float groundTop(vec2 xz) {
    if (Height.w < 0.5) {
        return -1.0e6;
    }
    ivec2 col = ivec2(floor(xz)) - ivec2(Height.xy);
    if (col.x < 0 || col.y < 0 || col.x >= int(Height.z) || col.y >= int(Height.z)) {
        return -1.0e6;
    }
    vec4 hm = texelFetch(HeightSampler, col, 0);
    return floor(hm.r * 255.0 + 0.5) + floor(hm.g * 255.0 + 0.5) * 256.0 - 64.0 - CamBlock.y;
}

mat3 rotation(vec3 axis, float angle) {
    float s = sin(angle);
    float c = cos(angle);
    float k = 1.0 - c;
    vec3 a = axis;
    return mat3(
        c + a.x * a.x * k, a.y * a.x * k + a.z * s, a.z * a.x * k - a.y * s,
        a.x * a.y * k - a.z * s, c + a.y * a.y * k, a.z * a.y * k + a.x * s,
        a.x * a.z * k + a.y * s, a.y * a.z * k - a.x * s, c + a.z * a.z * k);
}

void cull() {
    gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
    uv = vec2(0.0);
    tint = vec4(0.0);
    shape = vec4(0.0);
}

void main() {
    int id = gl_VertexID / 6;
    vec2 corner = CORNERS[gl_VertexID - id * 6];
    int nearCount = int(Counts.x + 0.5);
    bool far = id >= nearCount;
    uint pid = uint(far ? id - nearCount : id);
    int season = int(CamFrac.w + 0.5);
    uint seed = uint(season + 1) * 0x2545F491U ^ (far ? 0x632BE5ABU : 0x1B873593U);
    vec4 a = hash4(pid, seed);
    vec4 b = hash4(pid, seed ^ 0x85EBCA6BU);
    vec4 c = hash4(pid, seed ^ 0xC2B2AE35U);
    float box = far ? 64.0 : 32.0;
    float t = CamBlock.w * Params.w;
    float night = Light.z;

    float fall;
    float size;
    float sway;
    float freq;
    float kind;
    if (season == WINTER) {
        fall = 0.75 + 0.75 * b.x;
        size = 0.0095 + 0.011 * b.y + 0.022 * pow(b.y, 6.0);
        sway = 0.12 + 0.3 * b.z;
        freq = 0.8 + 1.5 * b.w;
        kind = 0.0;
    } else if (season == SPRING) {
        fall = 0.35 + 0.3 * b.x;
        size = 0.03 + 0.018 * b.y;
        sway = 0.35 + 0.5 * b.z;
        freq = 0.6 + 0.8 * b.w;
        kind = 1.0;
    } else if (season == SUMMER) {
        bool fly = night > 0.5 && c.w < 0.75;
        fall = -0.03 + 0.06 * b.x;
        size = fly ? 0.1 + 0.05 * b.y : 0.012 + 0.012 * b.y;
        sway = 0.45 + 0.4 * b.z;
        freq = 0.25 + 0.35 * b.w;
        kind = fly ? 3.0 : 2.0;
    } else {
        fall = 0.6 + 0.45 * b.x;
        size = 0.045 + 0.03 * b.y;
        sway = 0.3 + 0.5 * b.z;
        freq = 0.5 + 0.7 * b.w;
        kind = 4.0;
    }
    if (far) {
        size *= 1.45;
    }

    vec3 pos = a.xyz * box;
    float drift = 0.7 + 0.6 * c.x;
    pos.xz += vec2(Wind.x, Wind.z) * drift;
    pos.y -= fall * t;
    float ph = c.y * 6.2832;
    pos.x += sin(t * freq + ph) * sway;
    pos.z += cos(t * freq * 0.83 + ph * 1.7) * sway;
    if (season == SUMMER) {
        pos.y += sin(t * freq * 0.7 + ph * 2.3) * 0.4;
    } else if (season == WINTER) {
        pos.y += sin(t * freq * 1.3 + ph * 0.7) * sway * 0.25;
    }
    vec3 cam = CamBlock.xyz + CamFrac.xyz;
    vec3 rel = mod(pos - cam + 0.5 * box, box) - 0.5 * box;
    float dist = length(rel);
    float fade = far
        ? smoothstep(11.0, 14.0, dist) * (1.0 - smoothstep(24.0, 31.0, dist))
        : smoothstep(0.3, 0.8, dist) * (1.0 - smoothstep(11.0, 14.0, dist));
    vec3 local = CamFrac.xyz + rel;
    if (SkyTop.w > 0.5 && local.y < groundTop(local.xz) - 0.1) {
        fade = 0.0;
    }
    vec3 v = mat3(View) * rel;
    float depth = -v.z;
    if (fade < 0.004 || depth < 0.08) {
        cull();
        return;
    }

    float ppu = ProjMat[1][1] * Target.y * 0.5 / depth;
    float rpx = size * ppu;
    float q = max(size, 1.1 / ppu);
    float coverage = min(1.0, (size / q) * (size / q));
    float pad = kind == 3.0 ? 1.0 : 1.2;
    vec3 L = SunDir.xyz;
    vec3 V = rel / dist;
    float light = max(Light.x, 0.1);
    float forward = pow(max(dot(V, L), 0.0), 6.0) * SunDir.w;

    vec3 offset;
    vec3 normal = -V;
    if (kind == 0.0) {
        vec3 vv = mat3(View) * vec3(CloudC.x * drift, -fall * Params.w, CloudC.y * drift);
        vec2 sv = (vv.xy * depth + v.xy * vv.z) / (depth * depth);
        float sl = length(sv);
        vec2 e2 = sl > 1.0e-4 ? sv / sl : vec2(0.0, 1.0);
        e2 = e2.y < 0.0 ? -e2 : e2;
        vec2 e1 = vec2(e2.y, -e2.x);
        float streak = 0.5 * sl * depth / 70.0;
        offset = vec3(e1 * corner.x * q * pad + e2 * corner.y * (q * pad + streak), 0.0);
    } else if ((kind == 1.0 || kind == 4.0) && rpx > 1.5) {
        vec3 axis = normalize(c.xzw * 2.0 - 1.0 + vec3(0.0, 0.3, 0.0));
        float spin = (1.2 + 2.2 * a.w) * (b.w > 0.5 ? 1.0 : -1.0);
        mat3 r = rotation(axis, c.z * 6.2832 + t * spin);
        vec3 e1 = r * vec3(1.0, 0.0, 0.0);
        vec3 e2 = r * vec3(0.0, 0.0, 1.0);
        normal = cross(e1, e2);
        offset = mat3(View) * ((e1 * corner.x + e2 * corner.y) * q * pad);
    } else {
        offset = vec3(corner * q * pad, 0.0);
    }
    gl_Position = ProjMat * vec4(v + offset, 1.0);
    uv = corner * pad;

    float face = abs(dot(normal, L));
    vec3 col;
    float alpha = fade * coverage;
    float soft = smoothstep(1.4, 0.45, depth);
    if (kind == 0.0) {
        vec3 white = mix(vec3(0.7, 0.78, 0.95), vec3(0.93, 0.96, 1.0), Light.y);
        col = white * (0.3 + 0.75 * light) + SunColor.rgb * forward * 0.45 * light * (1.0 - 0.7 * Winter.x);
        alpha *= (0.78 + 0.22 * b.y) * (far ? 0.85 : 1.0) * (1.0 - 0.4 * soft);
    } else if (kind == 1.0) {
        col = mix(vec3(1.0, 0.7, 0.83), vec3(1.0, 0.88, 0.93), c.z) * light
            * (0.72 + 0.28 * face * SunDir.w) + SunColor.rgb * forward * 0.35 * light;
        alpha *= 0.95;
    } else if (kind == 2.0) {
        col = vec3(1.0, 0.93, 0.72) * max(light, 0.35) * (0.8 + forward);
        alpha *= 0.7;
    } else if (kind == 3.0) {
        float blink = smoothstep(-0.2, 0.9, sin(CamBlock.w * (0.9 + c.z) + c.x * 30.0));
        col = vec3(0.78, 1.0, 0.38) * blink * 1.3;
        alpha *= 1.0;
    } else {
        col = autumnColor(c.z) * light * (0.7 + 0.3 * face * SunDir.w) + SunColor.rgb * forward * 0.3 * light;
        alpha *= 0.97;
    }
    tint = vec4(col, alpha);
    shape = vec4(kind, a.w, q * ppu, soft);
}
