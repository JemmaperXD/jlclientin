#version 330

uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
uniform sampler2D NoiseSampler;
uniform sampler2D HeightSampler;
uniform sampler2D ProbeSampler;
uniform sampler2D ProbeBlurSampler;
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

#jldlc_include "storm_block.glsl"
#jldlc_include "storm_lib.glsl"

in vec2 texCoord;
flat in mat4 invProj;

out vec4 fragColor;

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

float linearFog(float d, float start, float end) {
    if (d <= start) {
        return 0.0;
    }
    if (d >= end) {
        return 1.0;
    }
    return (d - start) / (end - start);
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

float sq(float x) {
    return x * x;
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

vec3 ripLayer(vec2 g, float time, float seed) {
    vec2 id = floor(g);
    vec2 f = fract(g) - 0.5;
    vec2 acc = vec2(0.0);
    float spark = 0.0;
    for (int j = -1; j <= 1; j++) {
        for (int i = -1; i <= 1; i++) {
            vec2 cell = id + vec2(i, j);
            vec4 h = texelFetch(NoiseSampler, ivec2(mod(cell + seed, 256.0)), 0);
            vec2 o = f - (vec2(i, j) + (h.xy - 0.5) * 0.7);
            float period = 0.55 + h.z * 0.8;
            float t = fract(time / period + h.w);
            float d = length(o);
            float r = t * 0.5;
            float env = (1.0 - t) * (1.0 - t);
            float ring = exp(-sq((d - r) / 0.05)) * env;
            float ring2 = exp(-sq((d - r * 0.6) / 0.04)) * env * 0.5;
            acc += o / max(d, 1.0e-3) * (sin((d - r) * 80.0) * ring + sin((d - r * 0.6) * 90.0) * ring2);
            spark += exp(-d * d / 0.0012) * (1.0 - smoothstep(0.0, 0.07, t));
        }
    }
    return vec3(acc, spark);
}

vec3 rainRipples(vec2 xz, float time) {
    vec3 a = ripLayer(xz * 4.0, time, 0.0);
    vec3 b = ripLayer(mat2(1.0, 1.0, -1.0, 1.0) * xz * 2.5 + 17.3, time * 1.07, 91.0);
    return vec3((a.xy + b.xy * 0.7) * 0.32, a.z + b.z * 0.6);
}

vec3 probeSky(vec3 r, float rough) {
    vec2 uv = probeUV(r);
    uv.y = clamp(uv.y, 0.5 / 128.0, 1.0 - 0.5 / 128.0);
    vec3 sharp = textureLod(ProbeSampler, uv, 0.0).rgb;
    vec3 blur = textureLod(ProbeBlurSampler, vec2(uv.x, clamp(uv.y, 0.5 / 32.0, 1.0 - 0.5 / 32.0)), 0.0).rgb;
    return max(mix(sharp, blur, rough), Ambient.rgb);
}

vec3 reflection(vec3 origin, vec3 dirView, vec3 dirWorld, float jitter, out float hit) {
    hit = 0.0;
    int steps = int(Ambient.w);
    float maxDist = 56.0;
    float prevT = 0.02;
    for (int i = 0; i < 128; i++) {
        if (i >= steps) {
            break;
        }
        float x = (float(i) + jitter) / float(steps);
        float t = 0.05 + maxDist * x * x;
        vec3 q = origin + dirView * t;
        vec4 clip = ProjMat * vec4(q, 1.0);
        if (clip.w <= 0.01) {
            break;
        }
        vec2 uv = clip.xy / clip.w * 0.5 + 0.5;
        if (uv.x < 0.0 || uv.y < 0.0 || uv.x > 1.0 || uv.y > 1.0) {
            break;
        }
        ivec2 sp = ivec2(uv * Target.xy);
        float sd = depthAt(sp);
        if (sd < 1.0) {
            float sceneZ = -viewAt(vec2(sp) + 0.5, sd).z;
            float rayZ = -q.z;
            float thick = max(0.3, abs(dirView.z) * (t - prevT) * 1.6 + 0.25);
            if (rayZ > sceneZ + 0.01 && rayZ < sceneZ + thick) {
                float lo = prevT;
                float hi = t;
                for (int k = 0; k < 6; k++) {
                    float m = 0.5 * (lo + hi);
                    vec3 mq = origin + dirView * m;
                    vec4 mc = ProjMat * vec4(mq, 1.0);
                    vec2 muv = mc.xy / mc.w * 0.5 + 0.5;
                    ivec2 mp = ivec2(clamp(muv, 0.0, 1.0) * Target.xy);
                    float md = depthAt(mp);
                    float mz = md < 1.0 ? -viewAt(vec2(mp) + 0.5, md).z : 1.0e6;
                    if (-mq.z > mz + 0.01) {
                        hi = m;
                    } else {
                        lo = m;
                    }
                }
                vec3 hq = origin + dirView * hi;
                vec4 hc = ProjMat * vec4(hq, 1.0);
                vec2 huv = clamp(hc.xy / hc.w * 0.5 + 0.5, 0.0, 1.0);
                vec2 edge = min(huv, 1.0 - huv);
                hit = smoothstep(0.0, 0.07, min(edge.x, edge.y)) * (1.0 - smoothstep(maxDist * 0.6, maxDist, hi));
                vec3 c = texture(SceneSampler, huv).rgb;
                return mix(probeSky(dirWorld, 0.0), c, hit);
            }
        }
        prevT = t;
    }
    vec4 far = ProjMat * vec4(origin + dirView * 4000.0, 1.0);
    if (far.w > 0.01) {
        vec2 uv = far.xy / far.w * 0.5 + 0.5;
        if (uv.x > 0.0 && uv.y > 0.0 && uv.x < 1.0 && uv.y < 1.0 && depthAt(ivec2(uv * Target.xy)) >= 1.0) {
            vec2 edge = min(uv, 1.0 - uv);
            float k = smoothstep(0.0, 0.07, min(edge.x, edge.y));
            return mix(probeSky(dirWorld, 0.0), texture(SceneSampler, uv).rgb, k);
        }
    }
    return probeSky(dirWorld, 0.0);
}

float rainVeil(vec2 wxz, float dist) {
    vec2 drift = vec2(Drift.x, Drift.z) * 0.0625;
    float s = vnoise(wxz * 0.0625 - drift) * 0.65 + vnoise(wxz * 0.125 + 31.0 - drift * 2.0) * 0.35;
    return (s - 0.5) * 2.0 * smoothstep(16.0, 48.0, dist);
}

void main() {
    ivec2 px = ivec2(gl_FragCoord.xy);
    vec4 scene = texelFetch(SceneSampler, px, 0);
    float d = depthAt(px);
    if (d >= 1.0) {
        fragColor = scene;
        return;
    }
    vec3 p = viewAt(vec2(px) + 0.5, d);
    vec3 rel = mat3(InvView) * p;
    float dist = length(rel);
    vec3 V = rel / max(dist, 1.0e-4);

    float fogEnv = linearFog(dist, FogEnvironmentalStart, FogEnvironmentalEnd) * FogColor.a;
    float fogFar = linearFog(max(length(rel.xz), abs(rel.y)), FogRenderDistanceStart, FogRenderDistanceEnd) * FogColor.a;
    float fogK = max(fogEnv, fogFar);
    vec3 base = fogK < 0.97 ? clamp((scene.rgb - FogColor.rgb * fogK) / (1.0 - fogK), 0.0, 1.0) : scene.rgb;

    bool entity = false;
    if (Light.w > 0.5) {
        float terrain = texelFetch(TerrainDepthSampler, px, 0).r;
        float front = texelFetch(EntityDepthSampler, px, 0).r;
        entity = front < terrain && d >= front;
    }

    vec3 pr = viewPos(px + ivec2(1, 0));
    vec3 pl = viewPos(px - ivec2(1, 0));
    vec3 pu = viewPos(px + ivec2(0, 1));
    vec3 pd = viewPos(px - ivec2(0, 1));
    vec3 dx = abs(pr.z - p.z) < abs(p.z - pl.z) ? pr - p : p - pl;
    vec3 dy = abs(pu.z - p.z) < abs(p.z - pd.z) ? pu - p : p - pd;
    vec3 n = normalize(cross(dx, dy));
    if (dot(n, p) > 0.0) {
        n = -n;
    }
    vec3 nw = normalize(mat3(InvView) * n);
    vec3 local = CamFrac.xyz + rel;
    float time = CamBlock.w;
    float rain = CamFrac.w;
    float onlySky = Misc.w;
    float fade = 1.0 - smoothstep(Misc.z * 0.7, Misc.z, dist);

    float floorK = smoothstep(0.75, 0.85, nw.y);
    float wallK = 1.0 - smoothstep(0.2, 0.35, abs(nw.y));
    vec4 hm;
    bool mapped = column(local.xz - nw.xz * 0.02, hm);
    float top = mapped ? topOf(hm) : -1.0e6;
    float open = mapped ? smoothstep(top - 0.75, top - 0.45, local.y) : 1.0;
    float fluid = mapped && hm.b > 0.5 && abs(local.y - top) < 0.35 && floorK > 0.5 ? 1.0 : 0.0;
    float openWall = 1.0;
    vec3 outside = local + nw * 0.45;
    vec4 hmOut;
    if (column(outside.xz, hmOut)) {
        openWall = smoothstep(topOf(hmOut) - 0.6, topOf(hmOut) - 0.2, outside.y);
    }
    float exposedFloor = mix(1.0, open, onlySky);
    float exposedWall = mix(1.0, openWall, onlySky);
    vec3 col = base;
    float lum = dot(base, vec3(0.2126, 0.7152, 0.0722));
    vec2 wxz = CamBlock.xz + local.xz;

    if (!entity && fade > 0.0 && floorK > 0.0 && (exposedFloor > 0.0 || fluid > 0.5)) {
        float w = Wet.x * fade * exposedFloor;
        float pn = smoothstep(0.25, 0.75, vnoise(wxz * 0.0625) * 0.45 + vnoise(wxz * 0.25 + 17.0) * 0.35
            + vnoise(wxz * 0.5 + 41.0) * 0.2);
        float cover = clamp(Wet.y * (0.35 + 0.65 * Wet.x), 0.0, 1.0);
        float puddle = smoothstep(1.0 - cover, 1.0 - cover + 0.035, pn) * step(0.001, cover) * fade * exposedFloor;
        float rim = smoothstep(1.0 - cover - 0.1, 1.0 - cover, pn) * (1.0 - puddle) * step(0.001, cover) * w;

        float print = 0.0;
        vec2 ripple = vec2(0.0);
        vec3 pb = rel - PrintBound.xyz;
        if (Misc.x > 0.5 && dot(pb, pb) < PrintBound.w * PrintBound.w) {
            for (int i = 0; i < 32; i++) {
                if (float(i) >= Misc.x) {
                    break;
                }
                vec4 pp = Print[i];
                vec4 pdir = PrintDir[i];
                vec3 o = rel - pp.xyz;
                if (abs(o.y) > 0.4 || dot(o.xz, o.xz) > 4.0) {
                    continue;
                }
                float age = pp.w;
                if (age < 1.6) {
                    float rd = length(o.xz);
                    float r = 0.08 + age * 0.85;
                    float ring = exp(-sq((rd - r) / 0.1)) * (1.0 - age / 1.6);
                    ripple += o.xz / max(rd, 1.0e-3) * sin((rd - r) * 30.0) * ring * 0.35 * pdir.w;
                }
                vec2 fw = pdir.xy;
                vec2 lc = vec2(dot(o.xz, vec2(-fw.y, fw.x)) * pdir.z, dot(o.xz, fw));
                float sd = soleSdf(lc);
                float life = 1.0 - smoothstep(Misc.y * 0.35, Misc.y, age);
                print = max(print, (1.0 - smoothstep(-0.012, 0.012, sd)) * life * pdir.w);
            }
        }

        float crevice = clamp((0.42 - lum) * 1.6, 0.0, 1.0) * w * 0.35;
        float water = max(max(puddle * (1.0 - 0.8 * print), fluid), crevice);
        float spark = 0.0;
        float drops = rain * exposedFloor * (1.0 - smoothstep(10.0, 26.0, dist));
        if (drops > 0.001 && water > 0.02) {
            vec3 rr = rainRipples(wxz, time);
            ripple += rr.xy * drops * 0.75;
            spark = rr.z * drops * max(puddle, fluid) * 0.4;
        }
        vec2 wave = vec2(vnoise(wxz * 3.0 + time * 0.35) - 0.5, vnoise(wxz * 3.0 + 91.0 - time * 0.3) - 0.5) * 0.03;
        vec2 tilt = (ripple + wave) * max(water, 0.25);
        vec3 N = normalize(vec3(-tilt.x, 1.0, -tilt.y));

        float dark = clamp(Wet.w * w * (0.75 + 0.35 * puddle) + rim * 0.3 + print * 0.24 * w, 0.0, 0.85) * (1.0 - fluid);
        vec3 wetBase = mix(vec3(lum), base, 1.0 + 0.35 * dark) * (1.0 - 0.6 * dark);
        wetBase *= 1.0 - 0.5 * puddle * (1.0 - fluid);
        wetBase = mix(wetBase, vec3(dot(wetBase, vec3(0.2126, 0.7152, 0.0722))), fluid * (0.6 - 0.3 * stormDay()));

        vec3 R = reflect(V, N);
        float cosT = max(dot(-V, N), 0.0);
        float fresnel = 0.02 + 0.98 * pow(1.0 - cosT, 5.0);
        float bmx = max(base.r, max(base.g, base.b));
        float stone = 1.0 - smoothstep(0.12, 0.35, (bmx - min(base.r, min(base.g, base.b))) / max(bmx, 0.04));
        float strength = Wet.z * (water * mix(fresnel, 1.0, 0.3 - 0.02 * fluid)
            + (1.0 - water) * w * (fresnel * (0.6 + 0.35 * stone) + 0.04 + 0.1 * stone));
        strength = clamp(strength, 0.0, 1.0) * floorK;
        vec3 surface = wetBase;
        if (strength > 0.003) {
            float hit = 0.0;
            vec3 refl;
            float rough = 1.0 - smoothstep(0.1, 0.7, water);
            if (water > 0.02 && Ambient.w > 0.5) {
                refl = reflection(p + mat3(View) * N * 0.03, mat3(View) * R, R, ign(gl_FragCoord.xy), hit);
                refl = mix(refl, probeSky(R, 1.0), rough * (1.0 - hit) * 0.7);
            } else {
                refl = probeSky(R, rough);
            }
            float glint = pow(max(dot(R, SunDir.xyz), 0.0), mix(260.0, 3200.0, water)) * SunDir.w * (1.0 - hit)
                * mix(0.5, 3.0, water) * smoothstep(-0.05, 0.1, SunDir.y);
            refl += SunColor.rgb * glint;
            if (Flash.w > 0.001) {
                vec3 toF = normalize(Flash.xyz - rel);
                refl += FLASH_TINT * pow(max(dot(R, toF), 0.0), mix(60.0, 900.0, water)) * Flash.w * mix(0.6, 4.0, water)
                    * (1.0 - hit);
            }
            refl = max(refl, base * 0.45 + Ambient.rgb * 0.25);
            surface = mix(wetBase, refl, strength);
        }
        surface += max(textureLod(ProbeBlurSampler, vec2(0.25, 1.0 - 0.5 / 32.0), 0.0).rgb, Ambient.rgb) * spark * 0.9 * Wet.z;
        col = mix(col, surface, floorK);
    }

    if (!entity && fade > 0.0 && wallK > 0.0 && exposedWall > 0.0 && floorK < 1.0) {
        float w = Wet.x * fade * exposedWall * wallK * (0.55 + 0.45 * rain);
        vec3 tang = normalize(vec3(-nw.z, 0.0, nw.x));
        float u = dot(CamBlock.xyz + local, tang);
        float wy = CamBlock.y + local.y;
        float mpp = dist * 2.0 / (ProjMat[1][1] * Target.y);
        float across = mpp / max(sqrt(max(1.0 - sq(dot(V, tang)), 0.0)), 0.15);
        float fine = 1.0 - smoothstep(0.06, 0.16, across * 2.2);
        float soak = vnoise(vec2(u * 0.9 + 3.0, wy * 0.22)) * 0.6 + mix(0.5, vnoise(vec2(u * 2.2 + 17.0, wy * 0.5)), fine) * 0.4;
        soak = smoothstep(0.3, 0.7, soak);
        float film = smoothstep(0.55, 0.85, vnoise(vec2(u * 1.1 + 7.0, wy * 0.6 + time * (0.5 + 0.6 * rain))))
            * rain * (1.0 - smoothstep(6.0, 18.0, dist));
        float dark = clamp(Wet.w * w * (0.72 + 0.28 * soak), 0.0, 0.8);
        vec3 wetWall = mix(vec3(lum), base, 1.0 + 0.35 * dark) * (1.0 - 0.62 * dark);
        vec3 R = reflect(V, nw);
        float cosT = max(dot(-V, nw), 0.0);
        float fresnel = 0.04 + 0.96 * pow(1.0 - cosT, 5.0);
        vec3 refl = max(probeSky(R, 0.85 - 0.25 * film), base * 0.5 + Ambient.rgb * 0.2);
        float sheen = clamp(Wet.z * w * (fresnel * 0.65 + 0.035 + 0.04 * soak + 0.07 * film), 0.0, 0.6);
        col = mix(col, mix(wetWall, refl, sheen), wallK * (1.0 - floorK));
    }

    if (FlashInfo.z > 0.001) {
        vec3 toF = Flash.xyz - rel;
        vec3 L = toF / max(length(toF), 1.0e-3);
        float lam = clamp(dot(nw, L), 0.0, 1.0) * 0.7 + 0.3;
        float lit = mix(0.12, 1.0, max(open, wallK * openWall));
        float k = FlashInfo.z * lam * lit;
        col = col * (1.0 + k * 1.6) + FLASH_TINT * k * 0.035;
    }

    float airOpen = max(Light.z, max(open, openWall * wallK));
    float sigma = Deck.w * mix(0.12, 1.0, airOpen);
    float veil = rainVeil(wxz, dist) * rain * airOpen;
    float haze = (1.0 - exp(-sigma * dist)) * (1.0 + 0.35 * veil);
    haze = clamp(max(haze, fogFar), 0.0, 1.0);
    vec3 air = stormAir(normalize(vec3(V.x, max(V.y, 0.0) * 0.5, V.z))) * mix(0.78, 1.0, smoothstep(0.0, 0.25, V.y));
    col = mix(col, air, haze);
    float close = fogEnv * (1.0 - smoothstep(48.0, 128.0, FogEnvironmentalEnd));
    col = mix(col, FogColor.rgb, close);
    float dither = ign(gl_FragCoord.xy) - 0.5;
    fragColor = vec4(clamp(col + dither / 255.0, 0.0, 1.0), scene.a);
}
