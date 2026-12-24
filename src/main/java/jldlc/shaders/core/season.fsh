#version 330

uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
uniform sampler2D NoiseSampler;
uniform sampler2D HeightSampler;
uniform sampler2D TerrainDepthSampler;
uniform sampler2D EntityDepthSampler;

layout(std140) uniform Projection {
    mat4 ProjMat;
};

layout(std140) uniform Fog {
    vec4 FogColor;
    float FogEnvironmentalStart;
    float FogEnvironmentalEnd;
    float FogRenderDistanceStart;
    float FogRenderDistanceEnd;
    float FogSkyEnd;
    float FogCloudsEnd;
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

in vec2 texCoord;
flat in mat4 invProj;

out vec4 fragColor;

const int WINTER = 0;
const int SPRING = 1;
const int SUMMER = 2;

float depthAt(ivec2 p) {
    return texelFetch(DepthSampler, clamp(p, ivec2(0), ivec2(Target.xy) - 1), 0).r;
}

vec3 viewAt(vec2 pixel, float d) {
    vec2 ndc = pixel * Target.zw * 2.0 - 1.0;
    vec4 v = invProj * vec4(ndc, d * 2.0 - 1.0, 1.0);
    return v.xyz / v.w;
}

vec3 viewPos(ivec2 p) {
    return viewAt(vec2(p) + 0.5, depthAt(p));
}

uint mixBits(uint x) {
    x ^= x >> 16;
    x *= 0x7feb352dU;
    x ^= x >> 15;
    x *= 0x846ca68bU;
    x ^= x >> 16;
    return x;
}

vec4 hash4(ivec3 c, uint seed) {
    uvec3 u = uvec3(c + ivec3(1 << 29));
    uint h = mixBits(u.x * 73856093U ^ u.y * 19349663U ^ u.z * 83492791U ^ seed);
    return vec4(uvec4(h, h >> 8, h >> 16, h >> 24) & 0xFFU) / 255.0;
}

float vnoise(vec2 x) {
    vec2 p = floor(x);
    vec2 f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return textureLod(NoiseSampler, (p + f + 0.5) / 256.0, 0.0).r;
}

float luma(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

vec3 autumnColor(float t) {
    vec3 a = mix(vec3(0.96, 0.55, 0.16), vec3(0.84, 0.25, 0.13), smoothstep(0.0, 0.45, t));
    vec3 b = mix(vec3(0.98, 0.77, 0.25), vec3(0.60, 0.34, 0.17), smoothstep(0.55, 1.0, t));
    return mix(a, b, step(0.5, t));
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

float groundTop(vec2 xz) {
    vec4 hm;
    return column(xz, hm) ? topOf(hm) : -1.0e6;
}

vec2 columnSmooth(vec2 xz) {
    vec2 g = xz - 0.5;
    vec2 b = floor(g) + 0.5;
    vec2 f = fract(g);
    vec4 h00;
    vec4 h10;
    vec4 h01;
    vec4 h11;
    bool k00 = column(b, h00);
    bool k10 = column(b + vec2(1.0, 0.0), h10);
    bool k01 = column(b + vec2(0.0, 1.0), h01);
    bool k11 = column(b + vec2(1.0, 1.0), h11);
    vec2 v00 = k00 ? vec2(h00.a, step(0.5, h00.b)) : vec2(0.0, 1.0);
    vec2 v10 = k10 ? vec2(h10.a, step(0.5, h10.b)) : vec2(0.0, 1.0);
    vec2 v01 = k01 ? vec2(h01.a, step(0.5, h01.b)) : vec2(0.0, 1.0);
    vec2 v11 = k11 ? vec2(h11.a, step(0.5, h11.b)) : vec2(0.0, 1.0);
    return mix(mix(v00, v10, f.x), mix(v01, v11, f.x), f.y);
}

float linearFog(float d, float start, float end) {
    if (d <= start) {
        return 0.0;
    }
    if (d >= end) {
        return 1.0;
    }
    return (d - start) / (end - start);
}

float fbm(vec2 p, float fp, int octaves) {
    float sum = 0.0;
    float norm = 0.0;
    float amp = 1.0;
    for (int i = 0; i < octaves; i++) {
        float keep = 1.0 - smoothstep(0.3, 0.75, fp);
        sum += mix(0.5, vnoise(p), keep) * amp;
        norm += amp;
        p = mat2(2.0, -1.0, 1.0, 2.0) * p + vec2(37.0, 17.0);
        fp *= 2.236;
        amp *= 0.5;
    }
    return sum / norm;
}

float dayK() {
    return smoothstep(0.2, 0.9, Light.y);
}

float sunVis() {
    return SunDir.w * (1.0 - 0.7 * Winter.x);
}

vec3 airColor(vec3 dir) {
    float day = dayK();
    vec3 col = mix(vec3(0.075, 0.085, 0.11), vec3(0.7, 0.745, 0.81), day);
    col = mix(col, vec3(0.34, 0.38, 0.46), SunColor.w * (1.0 - day));
    vec3 L = SunDir.xyz;
    float warm = clamp((SunColor.r - SunColor.b) * 1.6, 0.0, 1.0);
    vec2 h = dir.xz / max(length(dir.xz), 1.0e-4);
    vec2 s = L.xz / max(length(L.xz), 1.0e-4);
    float toward = max(dot(h, s), 0.0);
    float low = 1.0 - smoothstep(-0.05, 0.45, dir.y);
    float g = max(dot(dir, L), 0.0);
    col += SunColor.rgb * SunDir.w * (warm * toward * toward * toward * low * low * 0.16 + pow(g, 12.0) * 0.12);
    return col;
}

float squall(vec3 dir) {
    float az = atan(dir.z, dir.x);
    return 1.0 + 0.24 * sin(3.0 * az + CloudC.z) + 0.13 * sin(5.0 * az - CloudC.w + 1.7);
}

float fallStreaks(vec3 dir) {
    float az = atan(dir.z, dir.x) * (1024.0 / 6.2831853);
    float s1 = vnoise(vec2(az, dir.y * 90.0 + CloudB.z));
    float s2 = vnoise(vec2(az * 2.0 + 57.0, dir.y * 170.0 + CloudB.w));
    return 0.5 + ((s1 + s2) * 0.5 - 0.5) * (1.0 - smoothstep(0.1, 0.4, abs(dir.y)));
}

vec3 winterSky(vec3 c, vec3 dir) {
    float cover = Winter.x;
    float y = dir.y;
    float t = Winter.z / max(y, 1.0e-3);
    vec3 col = c;
    if (cover > 0.001 && y > 0.01) {
        float day = dayK();
        float pa = 2.0 / (ProjMat[1][1] * Target.y);
        vec2 rel = dir.xz * t;
        float mpp = t * pa / max(y, 0.05);
        float big = fbm(CloudA.zw + rel / 640.0, mpp / 640.0, 3);
        vec2 u = CloudA.xy + rel / 80.0;
        float fp = mpp / 80.0;
        vec2 warp = vec2(fbm(u + vec2(19.0, 7.0), fp, 2), fbm(u + vec2(3.0, 41.0), fp, 2)) - 0.5;
        vec2 uw = u + warp * 1.1;
        float d = 0.6 * big + 0.4 * fbm(uw, fp, 5);
        float th = 0.5 - 0.42 * (cover - 0.5);
        float a = smoothstep(th - 0.07, th + 0.07, d) * clamp(cover * 4.0, 0.0, 1.0);
        float T = smoothstep(th, th + 0.3, d);
        float lift = SunColor.w * (1.0 - day);
        vec3 thin = mix(mix(vec3(0.1, 0.112, 0.14), vec3(0.71, 0.75, 0.81), day), vec3(0.42, 0.45, 0.52), lift);
        vec3 thick = mix(mix(vec3(0.045, 0.052, 0.07), vec3(0.32, 0.355, 0.42), day), vec3(0.22, 0.24, 0.29), lift);
        vec3 deck = mix(thin, thick, T);
        vec3 L = SunDir.xyz;
        vec2 sd = L.xz / max(length(L.xz), 1.0e-3);
        float ds = 0.6 * big + 0.4 * fbm(uw + sd * 0.5, fp, 3);
        float rim = clamp((d - ds) * 6.0, 0.0, 1.0);
        float g = max(dot(dir, L), 0.0);
        float thinK = (1.0 - T) * (1.0 - T);
        deck += SunColor.rgb * SunDir.w * (rim * 0.14 * (1.0 - 0.5 * T)
            + (pow(g, 8.0) * 0.14 + pow(g, 48.0) * 0.38) * mix(0.35, 1.0, thinK));
        col = mix(col, deck, a);
        float s = fbm(CloudB.xy + dir.xz * (t * 0.72) / 28.0, mpp * 0.72 / 28.0, 4);
        float sa = smoothstep(0.54, 0.74, s + (big - 0.5) * 0.6) * 0.38 * clamp(cover * 2.0 - 0.3, 0.0, 1.0);
        col = mix(col, mix(thick, thin, 0.2) * 0.9, sa);
    }
    float streak = fallStreaks(dir) - 0.5;
    vec3 air = airColor(dir) * (1.0 + 0.07 * streak * Params.x);
    float haze = 1.0 - exp(-max(Winter.w, 0.0) * 0.45 * t * squall(dir) * (1.0 + 0.2 * streak));
    haze = max(haze, 1.0 - smoothstep(0.0, 0.035, y));
    return mix(col, air, haze);
}

vec3 winterAir(vec3 clean, float dist, vec3 dir, float fogEnv, float fogFar) {
    float streak = (fallStreaks(dir) - 0.5) * smoothstep(20.0, 60.0, dist);
    float haze = 1.0 - exp(-Winter.w * dist * squall(dir) * (1.0 + 0.25 * streak));
    vec3 air = airColor(dir) * (1.0 + 0.07 * streak * Params.x);
    vec3 col = mix(clean, air, max(haze, fogFar));
    float close = fogEnv * (1.0 - smoothstep(48.0, 128.0, FogEnvironmentalEnd));
    return mix(col, FogColor.rgb, close);
}

vec3 surfaceNormal(ivec2 px, vec3 p) {
    vec3 pr = viewPos(px + ivec2(1, 0));
    vec3 pl = viewPos(px - ivec2(1, 0));
    vec3 pu = viewPos(px + ivec2(0, 1));
    vec3 pd = viewPos(px - ivec2(0, 1));
    vec3 dx = abs(pr.z - p.z) < abs(p.z - pl.z) ? pr - p : p - pl;
    vec3 dy = abs(pu.z - p.z) < abs(p.z - pd.z) ? pu - p : p - pd;
    vec3 n = normalize(cross(dx, dy));
    return dot(n, p) > 0.0 ? -n : n;
}

float soleSdf(vec2 p) {
    vec2 fore = (p - vec2(0.008, 0.07)) / vec2(0.07, 0.11);
    vec2 heel = (p - vec2(-0.004, -0.11)) / vec2(0.056, 0.062);
    float a = (length(fore) - 1.0) * 0.07;
    float b = (length(heel) - 1.0) * 0.056;
    vec2 q = p - vec2(0.0, -0.02);
    float arch = length(vec2(q.x - 0.012, max(abs(q.y) - 0.07, 0.0))) - 0.036;
    float k = 0.03;
    float h = clamp(0.5 + 0.5 * (b - a) / k, 0.0, 1.0);
    float ab = mix(b, a, h) - k * h * (1.0 - h);
    h = clamp(0.5 + 0.5 * (arch - ab) / k, 0.0, 1.0);
    return mix(arch, ab, h) - k * h * (1.0 - h);
}

float edgeShape(vec3 p, float footprint, out vec2 tilt, out float rim) {
    tilt = vec2(0.0);
    rim = 0.0;
    if (Height.w < 0.5) {
        return 1.0;
    }
    vec2 f = fract(p.xz);
    float near = 1.0 - smoothstep(0.08, 0.3, footprint);
    float occ = 0.0;
    for (int j = -1; j <= 1; j++) {
        for (int i = -1; i <= 1; i++) {
            if (i == 0 && j == 0) {
                continue;
            }
            float nt = groundTop(p.xz + vec2(i, j));
            if (nt < -1.0e5) {
                continue;
            }
            float diff = nt - p.y;
            float dd = length(vec2(i == 0 ? 0.0 : (i > 0 ? 1.0 - f.x : f.x), j == 0 ? 0.0 : (j > 0 ? 1.0 - f.y : f.y)));
            if (diff > 0.0) {
                float w = 1.0 - smoothstep(0.0, 0.9, dd);
                occ += clamp(diff * 0.6, 0.0, 1.0) * w * w * (i != 0 && j != 0 ? 0.6 : 1.0);
            } else if (diff < -0.4 && (i == 0 || j == 0)) {
                float e = 1.0 - smoothstep(0.0, 0.17, dd);
                e *= e;
                tilt += vec2(i, j) * e * near;
                rim = max(rim, e * near);
            }
        }
    }
    return 1.0 - 0.4 * min(occ, 1.0);
}

float bump(ivec2 t, int layer) {
    vec4 h = hash4(ivec3(t, layer), 41u);
    return vnoise(vec2(t) * 0.21 + float(layer) * 31.0) * 0.6 + h.x * 0.4;
}

vec2 bumpSlope(ivec2 t, int layer) {
    return vec2(bump(t + ivec2(1, 0), layer) - bump(t - ivec2(1, 0), layer),
        bump(t + ivec2(0, 1), layer) - bump(t - ivec2(0, 1), layer));
}

float drift(vec2 x, float fine) {
    return vnoise(x * 0.3) * 0.55
        + vnoise(vec2(x.x * 1.5 + x.y * 0.45, x.y * 0.6 - x.x * 0.25) + 13.0) * 0.16 * fine
        + vnoise(x * 4.5 + 29.0) * 0.035 * fine;
}

vec2 driftSlope(vec2 x, float footprint) {
    float fine = 1.0 - smoothstep(0.04, 0.2, footprint);
    float coarse = 1.0 - smoothstep(0.5, 2.5, footprint);
    if (coarse <= 0.0) {
        return vec2(0.0);
    }
    float e = 0.1;
    float c = drift(x, fine);
    return vec2(drift(x + vec2(e, 0.0), fine) - c, drift(x + vec2(0.0, e), fine) - c) / e * coarse;
}

float snowPrints(vec3 rel, float footprint, out vec2 slope, out float rim) {
    slope = vec2(0.0);
    rim = 0.0;
    vec3 pb = rel - PrintBound.xyz;
    if (PrintBound.w <= 0.0 || dot(pb, pb) > PrintBound.w * PrintBound.w) {
        return 0.0;
    }
    float blur = max(footprint * 0.6, 0.002);
    float dent = 0.0;
    for (int i = 0; i < 32; i++) {
        vec4 pp = Print[i];
        vec4 pd = PrintDir[i];
        vec3 o = rel - pp.xyz;
        if (abs(o.y) > 0.5 || dot(o.xz, o.xz) > 0.2) {
            continue;
        }
        vec2 fw = pd.xy;
        vec2 side = vec2(-fw.y, fw.x) * pd.z;
        vec2 lc = vec2(dot(o.xz, side), dot(o.xz, fw));
        float sd = soleSdf(lc);
        if (sd > 0.05) {
            continue;
        }
        float life = (1.0 - smoothstep(Wind.y * 0.5, Wind.y, pp.w)) * pd.w;
        float inner = (1.0 - smoothstep(-0.004 - blur, 0.002 + blur, sd)) * life;
        float wall = exp(-pow((sd + 0.0025) / (0.006 + blur), 2.0)) * life;
        float ring = exp(-pow((sd - 0.013) / (0.009 + blur), 2.0)) * life * 0.6;
        float e = 0.006;
        vec2 g = vec2(soleSdf(lc + vec2(e, 0.0)) - soleSdf(lc - vec2(e, 0.0)),
            soleSdf(lc + vec2(0.0, e)) - soleSdf(lc - vec2(0.0, e))) / (2.0 * e);
        vec2 gw = side * g.x + fw * g.y;
        slope += gw * (1.3 * wall - 2.2 * ((sd - 0.013) / 0.009) * ring);
        float tread = 0.88 + 0.12 * smoothstep(-0.3, 0.3, sin(lc.y * 170.0)) * (1.0 - smoothstep(0.002, 0.006, blur));
        dent = max(dent, inner * tread);
        rim = max(rim, ring);
    }
    return dent;
}

float voronoiEdge(vec2 x) {
    vec2 id = floor(x);
    vec2 f = fract(x);
    float d1 = 8.0;
    float d2 = 8.0;
    for (int j = -1; j <= 1; j++) {
        for (int i = -1; i <= 1; i++) {
            vec2 g = vec2(i, j);
            vec4 h = hash4(ivec3(ivec2(id + g), 5), 61u);
            vec2 o = g + 0.15 + 0.7 * h.xy - f;
            float d = dot(o, o);
            if (d < d1) {
                d2 = d1;
                d1 = d;
            } else if (d < d2) {
                d2 = d;
            }
        }
    }
    return sqrt(d2) - sqrt(d1);
}

float sparkle(vec2 x, vec3 H, float footprint) {
    float acc = 0.0;
    for (int layer = 0; layer < 2; layer++) {
        float cell = layer == 0 ? 0.02 : 0.06;
        float vis = 1.0 - smoothstep(cell * 0.2, cell * 0.6, footprint);
        if (vis <= 0.0) {
            continue;
        }
        vec2 g = x / cell;
        vec4 h = hash4(ivec3(ivec2(floor(g)), layer + 7), 97u);
        vec4 t = hash4(ivec3(ivec2(floor(g)), layer + 11), 211u);
        vec2 o = fract(g) - (0.25 + 0.5 * h.xy);
        float spot = 1.0 - smoothstep(0.04, 0.14 + footprint / cell * 0.5, length(o));
        vec3 fn = normalize(vec3((t.x - 0.5) * 2.8, 1.0, (t.y - 0.5) * 2.8));
        float spec = pow(max(dot(fn, H), 0.0), 240.0);
        acc += spec * spot * vis * (layer == 0 ? 6.0 : 3.5);
    }
    return acc;
}

vec3 iceSurface(vec2 wxz, vec3 V, vec3 illum, float footprint, float light, float skyB) {
    vec2 warp = vec2(vnoise(wxz * 0.6 + 3.0), vnoise(wxz * 0.6 + 71.0)) - 0.5;
    float big = voronoiEdge(wxz / 2.6 + warp * 0.9);
    float fine = voronoiEdge(wxz / 0.9 + warp * 1.6 + 7.3);
    float nearK = 1.0 - smoothstep(0.02, 0.08, footprint);
    float crack = (1.0 - smoothstep(0.0, 0.02 + footprint / 2.6, big)) * 0.55
        + (1.0 - smoothstep(0.0, 0.012 + footprint / 0.9, fine)) * 0.25 * nearK;
    float cloud = vnoise(wxz * 0.35 + 19.0) * 0.6 + vnoise(wxz * 1.7 + 5.0) * 0.4;
    vec3 deep = mix(vec3(0.3, 0.44, 0.56), vec3(0.52, 0.64, 0.74), smoothstep(0.3, 0.8, cloud));
    vec3 ice = deep * illum;
    ice = mix(ice, vec3(0.82, 0.88, 0.94) * illum, crack);
    float fres = 0.04 + 0.96 * pow(1.0 - abs(V.y), 5.0);
    vec3 skyRef = mix(vec3(0.66, 0.75, 0.9), SkyTop.rgb, 0.35) * skyB;
    ice = mix(ice, skyRef, fres * 0.55);
    ice += SunColor.rgb * pow(max(dot(reflect(V, vec3(0.0, 1.0, 0.0)), SunDir.xyz), 0.0), 400.0) * light * 2.5;
    return ice;
}

vec3 snowLight(vec3 N, float ao, float dent, float skyB, float blockLight) {
    vec3 L = SunDir.xyz;
    float sunK = sunVis();
    float low = (1.0 - smoothstep(0.05, 0.45, L.y)) * sunK;
    vec3 amb = mix(vec3(0.46, 0.54, 0.76), vec3(0.64, 0.7, 0.82), Light.y) * 0.95;
    amb = mix(amb, mix(vec3(0.44, 0.48, 0.58), vec3(0.86, 0.89, 0.94), Light.y), 0.75 * Winter.x);
    amb = mix(amb, amb * vec3(1.06, 0.93, 1.0), 0.5 * low) * (1.0 - 0.2 * low);
    float wrap = clamp((dot(N, L) + 0.35) / 1.35, 0.0, 1.0);
    float direct = wrap * (1.0 + 0.5 * low) + 0.3 * low;
    float sky0 = 0.72 + 0.28 * max(N.y, 0.0);
    vec3 illum = skyB * (amb * ao * sky0 * (1.0 - 0.3 * dent) + SunColor.rgb * direct * sunK * 0.36);
    return illum + vec3(1.0, 0.76, 0.5) * blockLight * blockLight * 0.85 * (1.0 - 0.7 * skyB);
}

float openAbove(vec3 rel, float rise, float footprint) {
    vec3 q = mat3(View) * (rel + vec3(0.0, rise, 0.0));
    vec4 clip = ProjMat * vec4(q, 1.0);
    if (clip.w <= 1.0e-4) {
        return 0.0;
    }
    vec2 s = (clip.xy / clip.w * 0.5 + 0.5) * Target.xy;
    if (s.x < 0.0 || s.y < 0.0 || s.x >= Target.x || s.y >= Target.y) {
        return 0.0;
    }
    ivec2 sp = ivec2(s);
    float d = depthAt(sp);
    if (d >= 1.0) {
        return 1.0;
    }
    float gap = length(viewAt(vec2(sp) + 0.5, d)) - length(q);
    float t = 0.03 + footprint * 6.0;
    return smoothstep(t, t * 2.0, gap);
}

float leafSnow(vec3 rel, vec3 local, vec3 face, float footprint, out float seed) {
    vec3 w = CamBlock.xyz + local;
    vec3 tang = vec3(-face.z, 0.0, face.x);
    float u = dot(w, tang);
    vec2 tq = floor(vec2(u, w.y) * 16.0);
    int plane = int(floor(dot(w, abs(face)) + 0.5));
    vec4 h = hash4(ivec3(ivec2(tq), plane), 29u);
    seed = h.z;
    float far = smoothstep(0.035, 0.09, footprint);
    if (far >= 1.0) {
        return 0.3;
    }
    vec3 relQ = rel + tang * ((tq.x + 0.5) / 16.0 - u) + vec3(0.0, (tq.y + 0.5) / 16.0 - w.y, 0.0);
    float o1 = openAbove(relQ, 1.0 / 16.0, footprint);
    float o2 = openAbove(relQ, 2.0 / 16.0, footprint);
    float clump = vnoise(vec2(u, w.y) * 1.4 + 3.0);
    float o = o1 * max(o2, step(h.x, 0.25 + 0.3 * clump));
    o = max(o, o2 * step(h.w, 0.3 * clump));
    o = max(o, step(h.y, 0.04 + 0.14 * clump));
    return mix(o, 0.3, far);
}

vec3 plantWinter(vec3 base, vec3 rel, vec3 local, float above, float plantH, float footprint, float skyB,
                 float blockLight, float melt) {
    float lum = luma(base);
    float mx = max(base.r, max(base.g, base.b));
    float mn = min(base.r, min(base.g, base.b));
    float sat = (mx - mn) / max(mx, 0.03);
    float hue = max(smoothstep(0.0, 0.1, (base.b - base.g) / max(mx, 0.03)),
        1.0 - smoothstep(0.55, 0.72, base.g / max(base.r, 0.01)));
    float petal = smoothstep(0.35, 0.65, sat) * hue;
    float cover = Params.y * melt;
    float hn = clamp(above / plantH, 0.0, 1.0);
    vec3 lit = snowLight(vec3(0.0, 1.0, 0.0), 0.92, 0.0, skyB, blockLight);
    vec3 cold = mix(vec3(lum), base, 0.25 + 0.45 * petal) * vec3(0.9, 0.97, 1.1);
    float frost = (0.4 + 0.3 * hn) * (1.0 - 0.5 * petal) * (0.35 + 0.65 * cover);
    vec3 col = mix(cold, lit * vec3(0.8, 0.86, 0.96), frost);
    float far = smoothstep(0.035, 0.09, footprint);
    float wy = CamBlock.y + local.y;
    vec3 relQ = rel + vec3(0.0, (floor(wy * 16.0) + 0.5) / 16.0 - wy, 0.0);
    float tip = far < 1.0 ? openAbove(relQ, 1.0 / 16.0, footprint) : 0.0;
    col = mix(col, lit * 0.93, mix(tip, 0.2, far) * cover);
    float line = (0.07 + 0.15 * vnoise((CamBlock.xz + local.xz) * 2.3 + 7.0)) * cover;
    float soft = 0.015 + footprint;
    return mix(col, lit * 0.9, 1.0 - smoothstep(line - soft, line + soft, above));
}

vec3 winter(vec3 base, ivec2 px, vec3 p) {
    vec3 n = surfaceNormal(px, p);
    vec3 nw = normalize(mat3(InvView) * n);
    vec3 rel = mat3(InvView) * p;
    float dist = length(rel);
    float fade = 1.0 - smoothstep(Wind.w * 0.8, Wind.w, dist);
    if (fade <= 0.0) {
        return base;
    }
    vec3 V = rel / max(dist, 1.0e-4);
    vec3 local = CamFrac.xyz + rel;
    float vertical = 1.0 - smoothstep(0.15, 0.3, abs(nw.y));
    vec3 face = abs(nw.x) > abs(nw.z) ? vec3(sign(nw.x), 0.0, 0.0) : vec3(0.0, 0.0, sign(nw.z));
    vec3 nIn = vertical > 0.5 ? face : nw;
    vec3 inside = local - nIn * 0.03;
    vec4 hm;
    bool mapped = column(inside.xz, hm);
    float top = mapped ? topOf(hm) : -1.0e6;
    int bits = mapped ? int(hm.b * 255.0 + 0.5) : 0;
    float plantH = float(bits & 15);
    float above = local.y - top;
    bool plant = plantH > 0.0 && above > 0.04 && above < plantH + 0.05;
    if (!plant && mapped && above > 0.04) {
        vec2 cell = floor(local.xz);
        for (int j = -1; j <= 1 && !plant; j++) {
            for (int i = -1; i <= 1 && !plant; i++) {
                vec2 nc = cell + vec2(i, j);
                vec2 gap = max(max(nc - local.xz, local.xz - nc - 1.0), 0.0);
                vec4 hn;
                if (max(gap.x, gap.y) > 0.3 || !column(nc + 0.5, hn)) {
                    continue;
                }
                float nh = float(int(hn.b * 255.0 + 0.5) & 15);
                float na = local.y - topOf(hn);
                if (nh > 0.0 && na > 0.04 && na < nh + 0.05) {
                    plant = true;
                    plantH = nh;
                    above = na;
                }
            }
        }
    }
    vec3 outside = local + nIn * 0.45;
    vec4 hmOut;
    float sky = 1.0;
    if (!plant && SkyTop.w > 0.5 && column(outside.xz, hmOut)) {
        float airTop = topOf(hmOut);
        sky = smoothstep(airTop - 0.6, airTop - 0.2, outside.y);
    }
    float lum = luma(base);
    float mx = max(base.r, max(base.g, base.b));
    bool canopy = (bits & 64) != 0 && inside.y > top - 6.0 && inside.y < top + 0.05
        && (base.g >= base.r * 0.8 || base.b > base.g);
    float leafy = plant ? 0.0 : max(smoothstep(0.1, 0.28, (base.g - max(base.r, base.b)) / max(mx, 0.03)),
        canopy ? 1.0 : 0.0) * smoothstep(0.006, 0.03, mx);
    if (sky <= 0.0 && leafy <= 0.0) {
        return base;
    }
    vec2 wxz = CamBlock.xz + local.xz;
    float wy = CamBlock.y + local.y;
    float footprint = dist * 2.0 / (ProjMat[1][1] * Target.y) / max(abs(dot(V, nw)), 0.2);
    float k = sky * fade;
    float day = Light.y;
    float skyB = 0.34 + 0.66 * day;
    skyB += (1.0 - skyB) * SunColor.w;
    vec2 pq = footprint < 0.06 ? (floor(wxz * 16.0) + 0.5) / 16.0 : wxz;
    vec2 smoothCol = columnSmooth(local.xz - nIn.xz * 0.03);
    float blockLight = smoothCol.x;
    float melt = 1.0 - smoothstep(0.74, 0.93, blockLight + (vnoise(pq * 3.0 + 17.0) - 0.5) * 0.08);
    if (plant) {
        vec3 frozen = plantWinter(base, rel, local, above, plantH, footprint, skyB, blockLight, melt);
        return mix(base, frozen, fade);
    }
    vec3 frost = vec3(lum) * vec3(0.95, 1.0, 1.08) * 1.12 + 0.02;
    vec3 result = mix(base, frost, clamp(0.12 * k * Params.y, 0.0, 1.0));
    if (leafy > 0.0) {
        vec3 cold = mix(vec3(lum), base, 0.5) * vec3(0.86, 0.96, 1.1);
        vec3 icy = snowLight(normalize(nw + vec3(0.0, 0.6, 0.0)), 0.9, 0.0, skyB, blockLight);
        cold = mix(cold, icy * vec3(0.8, 0.86, 0.96), 0.2 * sky * Params.y);
        result = mix(result, cold, leafy * fade * (0.55 + 0.45 * sky));
        if (vertical > 0.5 && k > 0.0) {
            float seed;
            float s = leafSnow(rel, local, face, footprint, seed);
            vec3 lit = snowLight(normalize(face * 0.45 + vec3(0.0, 1.0, 0.0)), 0.9, 0.0, skyB, blockLight);
            result = mix(result, lit * (0.86 + 0.08 * seed), clamp(s * leafy * k * Params.y * melt, 0.0, 1.0));
        }
    }
    if (sky <= 0.0) {
        return result;
    }

    float nearTop = mapped ? 1.0 - smoothstep(0.02 + dist * 0.0015, 0.05 + dist * 0.003, abs(local.y - top)) : 0.0;
    float up = max(smoothstep(0.6, 0.85, nw.y), nearTop);
    float breakup = vnoise(pq * 0.11 + 3.1) * 0.55 + vnoise(pq * 0.47 + 11.0) * 0.3 + vnoise(pq * 2.3 + 5.0) * 0.15;
    float amount = smoothstep(0.0, 0.1, breakup + Params.y * 1.5 - 0.95) * melt;

    float cap = 0.0;
    float capShade = 0.0;
    float capDepth = 0.2;
    float capBelow = 0.0;
    float u = 0.0;
    if (vertical > 0.0 && mapped) {
        float blockTop = floor(inside.y) + 1.0;
        if (abs(top - blockTop) < 0.02) {
            vec2 tang = vec2(-face.z, face.x);
            u = dot(wxz, tang);
            ivec3 blk = ivec3(floor(CamBlock.xyz + inside));
            float tx = floor(fract(u) * 16.0);
            vec4 h = hash4(blk, 131u + uint(tx) * 7919u);
            float texels = floor(2.2 + 2.0 * vnoise(vec2(u * 0.9, float(blk.y) * 0.37 + 5.0)) + h.x * 1.8);
            capBelow = blockTop - inside.y;
            capDepth = texels / 16.0;
            float hard = step(floor(capBelow * 16.0), texels - 1.0);
            float soft = 1.0 - smoothstep(capDepth - footprint, capDepth + footprint, capBelow);
            cap = mix(hard, soft, smoothstep(0.03, 0.08, footprint)) * vertical;
            float under = capBelow - capDepth;
            capShade = (1.0 - smoothstep(0.0, 0.12, under)) * step(0.0, under) * vertical;
        }
    }

    bool fluid = mapped && hm.b > 0.5 && abs(local.y - top) < 0.35 && up > 0.5;
    float snowK = max(up, cap) * amount * k;
    result *= 1.0 - 0.25 * capShade * amount * k;
    if (snowK <= 0.001 && !fluid) {
        return result;
    }

    bool onCap = cap > up;
    float detail = 1.0 - smoothstep(0.03, 0.08, footprint);
    vec3 N;
    float dent = 0.0;
    float rim = 0.0;
    float edgeRim = 0.0;
    float ao = 1.0;
    ivec2 t;
    int layer;
    if (onCap) {
        vec3 tu = vec3(-face.z, 0.0, face.x);
        t = ivec2(int(floor(u * 16.0)), int(floor(wy * 16.0)));
        layer = 64 + int(face.x * 3.0 + face.z * 7.0);
        vec2 bs = bumpSlope(t, layer) * 0.55 * detail;
        float roundTop = 1.0 - smoothstep(0.0, capDepth * 0.45, capBelow);
        float roundBottom = smoothstep(capDepth * 0.5, capDepth, capBelow);
        N = normalize(face - tu * bs.x + vec3(0.0, 0.9 * roundTop - 0.6 * roundBottom - bs.y, 0.0));
        edgeRim = roundTop;
    } else {
        t = ivec2(floor(wxz * 16.0));
        layer = int(floor(wy + 0.5));
        N = nw.y > 0.97 || nearTop > 0.5 ? vec3(0.0, 1.0, 0.0) : nw;
        if (N.y > 0.9) {
            vec2 printSlope;
            vec2 edgeTilt;
            dent = snowPrints(rel, footprint, printSlope, rim);
            ao = edgeShape(vec3(inside.x, local.y - 0.02, inside.z), footprint, edgeTilt, edgeRim);
            vec2 slope = driftSlope(wxz, footprint) * 0.35 + printSlope
                + bumpSlope(t, layer) * 0.5 * detail * (1.0 - dent);
            N = normalize(vec3(-slope.x + edgeTilt.x * 1.1, 1.0, -slope.y + edgeTilt.y * 1.1));
        }
    }

    vec3 L = SunDir.xyz;
    float sunK = sunVis();
    vec3 illum = snowLight(N, ao, dent, skyB, blockLight);

    float b0 = bump(t, layer);
    vec4 g = hash4(ivec3(t, layer + 5), 17u);
    float albedo = 0.9 + ((b0 - 0.5) * 0.08 + (g.x - 0.5) * 0.03) * detail - 0.06 * dent + 0.03 * rim
        + 0.03 * edgeRim;
    vec3 snow = albedo * illum;
    vec3 H = normalize(L - V);
    float light = sunK * skyB;
    if (!onCap) {
        snow += SunColor.rgb * sparkle(wxz, H, footprint) * light * (1.0 - dent);
    }
    snow += SunColor.rgb * (pow(max(dot(N, H), 0.0), 30.0) * 0.08 + pow(max(dot(reflect(V, N), L), 0.0), 6.0) * 0.06) * light;

    if (fluid) {
        vec3 ice = iceSurface(wxz, V, illum, footprint, light, skyB);
        float shore = 1.0 - smoothstep(0.55, 0.95, smoothCol.y);
        float dust = smoothstep(0.5, 0.8, vnoise(wxz * 0.45 + 40.0) * 0.65 + vnoise(wxz * 2.2) * 0.35);
        dust = max(dust * 0.8, shore) * Params.y;
        snow = mix(ice, snow, clamp(dust, 0.0, 1.0));
        snowK = k;
    }
    return mix(result, snow, clamp(snowK, 0.0, 1.0));
}

vec3 litter(vec3 c, ivec2 px, vec3 p, int season) {
    vec3 n = surfaceNormal(px, p);
    vec3 nw = mat3(InvView) * n;
    float up = smoothstep(0.5, 0.85, nw.y);
    if (up <= 0.0) {
        return c;
    }
    vec3 rel = mat3(InvView) * p;
    float dist = length(rel);
    float fade = 1.0 - smoothstep(min(Wind.w, 96.0) * 0.7, min(Wind.w, 96.0), dist);
    if (fade <= 0.0) {
        return c;
    }
    vec3 local = CamFrac.xyz + rel;
    float top = groundTop(local.xz);
    float exposed = SkyTop.w > 0.5 && top > -1.0e5 ? smoothstep(top - 1.0, top - 0.5, local.y) : 1.0;
    float k = up * exposed * fade;
    if (k <= 0.001) {
        return c;
    }
    vec2 wxz = CamBlock.xz + local.xz;
    float lit = clamp(mix(Light.x, luma(c) / 0.4, 0.35), 0.03, 1.0);
    float cell = season == SPRING ? 0.3 : 0.4;
    float chance = Params.y * (season == SPRING ? 0.32 : 0.5);
    vec2 g = wxz / cell;
    vec2 id = floor(g);
    vec4 h = hash4(ivec3(ivec2(id), 3), season == SPRING ? 5u : 9u);
    if (h.w > chance) {
        return c;
    }
    vec2 o = (fract(g) - (0.4 + h.xy * 0.2)) * cell;
    float a = h.z * 6.2832;
    vec2 q = mat2(cos(a), sin(a), -sin(a), cos(a)) * o;
    float shape;
    vec3 col;
    if (season == SPRING) {
        vec2 e = q / vec2(0.07, 0.045);
        shape = 1.0 - smoothstep(0.8, 1.0, length(e));
        shape *= smoothstep(0.012, 0.03, length(q - vec2(0.07, 0.0)));
        col = mix(vec3(1.0, 0.70, 0.82), vec3(1.0, 0.87, 0.92), h.y);
    } else {
        vec2 e = q / vec2(0.1, 0.055);
        float lens = length(vec2(e.x, e.y / max(0.12, 1.0 - 0.6 * abs(e.x))));
        shape = 1.0 - smoothstep(0.8, 1.0, lens);
        shape *= 1.0 - 0.3 * (1.0 - smoothstep(0.0, 0.005, abs(q.y))) * step(abs(e.x), 0.85);
        col = autumnColor(h.y);
    }
    return mix(c, col * lit, shape * k);
}

vec3 grade(vec3 c, bool sky, bool entity, vec3 dir, float dist, vec3 world, int season) {
    float lum = luma(c);
    float day = Light.y;
    float sat = max(c.r, max(c.g, c.b)) - min(c.r, min(c.g, c.b));
    float airFloor = 0.1;
    if (season == SPRING) {
        c = mix(vec3(lum), c, 1.12 + 0.12 * (1.0 - sat));
        c = c * vec3(1.03, 1.0, 1.025) + vec3(0.012, 0.004, 0.01) * day;
        if (sky) {
            c = mix(c, c * vec3(1.06, 0.97, 1.05), 0.5);
        } else {
            float haze = (1.0 - exp(-dist / 120.0)) * 0.22;
            c = mix(c, vec3(0.96, 0.86, 0.93) * max(day, airFloor), haze);
        }
    } else if (season == SUMMER) {
        float k = 0.35 + 0.65 * day;
        c = mix(c, mix(vec3(lum), c, 1.22) * vec3(1.05, 1.0, 0.92), k);
        if (sky) {
            c = mix(c, c * vec3(0.9, 1.0, 1.12), 0.5 * day);
        }
        float s = max(dot(dir, SunDir.xyz), 0.0);
        c += vec3(1.0, 0.8, 0.52) * (pow(s, 10.0) * 0.12 + pow(s, 120.0) * 0.22) * SunDir.w * day;
    } else {
        float green = smoothstep(0.02, 0.1, c.g - max(c.r, c.b)) * smoothstep(0.02, 0.08, lum);
        if (!sky && !entity && green > 0.0) {
            float t = vnoise(world.xz * 0.18) * 0.7 + vnoise(world.xz * 0.9 + 13.0) * 0.3;
            vec3 leaf = autumnColor(t) * clamp(lum / 0.32, 0.0, 1.25);
            c = mix(c, leaf, green * 0.88);
        }
        c = mix(vec3(luma(c)), c, 1.08) * vec3(1.06, 0.99, 0.86);
        if (sky) {
            c = mix(c, c * vec3(1.1, 0.96, 0.82), 0.5);
        } else {
            float haze = (1.0 - exp(-dist / 90.0)) * 0.3;
            c = mix(c, vec3(0.93, 0.78, 0.6) * max(day, airFloor), haze);
        }
    }
    return c;
}

void main() {
    ivec2 px = ivec2(gl_FragCoord.xy);
    vec3 scene = texelFetch(SceneSampler, px, 0).rgb;
    float d = depthAt(px);
    bool sky = d >= 1.0;
    vec2 ndc = (vec2(px) + 0.5) * Target.zw * 2.0 - 1.0;
    vec3 p = vec3(0.0);
    vec3 dirView;
    float sceneDist;
    if (sky) {
        vec4 v = invProj * vec4(ndc, 1.0, 1.0);
        dirView = normalize(v.xyz / v.w);
        sceneDist = 1.0e6;
    } else {
        p = viewAt(vec2(px) + 0.5, d);
        dirView = normalize(p);
        sceneDist = length(p);
    }
    vec3 dir = normalize(mat3(InvView) * dirView);
    int season = int(CamFrac.w + 0.5);
    vec3 c = scene;
    vec3 world = CamBlock.xyz + CamFrac.xyz + dir * min(sceneDist, 512.0);
    bool entity = false;
    if (!sky && Counts.z > 0.5) {
        float terrain = texelFetch(TerrainDepthSampler, px, 0).r;
        float front = texelFetch(EntityDepthSampler, px, 0).r;
        entity = front < terrain && d >= front;
    }
    if (season == WINTER) {
        if (sky) {
            if (Winter.w >= 0.0) {
                c = winterSky(c, dir);
            }
        } else {
            vec3 rel = mat3(InvView) * p;
            float fogEnv = linearFog(sceneDist, FogEnvironmentalStart, FogEnvironmentalEnd) * FogColor.a;
            float fogFar = linearFog(max(length(rel.xz), abs(rel.y)), FogRenderDistanceStart, FogRenderDistanceEnd)
                * FogColor.a;
            float fogK = max(fogEnv, fogFar);
            vec3 clean = fogK < 0.97 ? clamp((c - FogColor.rgb * fogK) / (1.0 - fogK), 0.0, 1.0) : c;
            if (!entity && Params.y > 0.001) {
                clean = winter(clean, px, p);
            }
            c = Winter.w >= 0.0 ? winterAir(clean, sceneDist, dir, fogEnv, fogFar) : mix(clean, FogColor.rgb, fogK);
        }
    } else {
        if (!sky && !entity && season != SUMMER && Params.y > 0.001) {
            c = litter(c, px, p, season);
        }
        if (Params.z > 0.5) {
            c = grade(c, sky, entity, dir, sky ? 1.0e4 : sceneDist, world, season);
        }
    }
    float dither = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5;
    fragColor = vec4(clamp(c + dither / 255.0, 0.0, 1.0), 1.0);
}
