#version 330

uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
uniform sampler2D NoiseSampler;
uniform sampler2D HeightSampler;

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

layout(std140) uniform JldlcWet {
    vec4 Target;
    mat4 InvView;
    mat4 View;
    vec4 CamBlock;
    vec4 CamFrac;
    vec4 Wet;
    vec4 Sun;
    vec4 SunColor;
    vec4 SkyColor;
    vec4 Height;
    vec4 March;
    vec4 Ambient;   // rgb: the dimmest the reflected sky gets (night, FullBright), w: unused
    vec4 PrintBound;
    vec4 Print[32];
    vec4 PrintDir[32];
};

in vec2 texCoord;
flat in mat4 invProj;

out vec4 fragColor;

float ign(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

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

float vnoise(vec2 x) {
    vec2 p = floor(x);
    vec2 f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return textureLod(NoiseSampler, (p + f + 0.5) / 256.0, 0.0).r;
}

float puddleNoise(vec2 xz) {
    return vnoise(xz * 0.0625) * 0.45 + vnoise(xz * 0.25 + 17.0) * 0.35 + vnoise(xz * 0.5 + 41.0) * 0.2;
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

float vanillaFog(vec3 rel) {
    float sph = length(rel);
    float cyl = max(length(rel.xz), abs(rel.y));
    return max(linearFog(sph, FogEnvironmentalStart, FogEnvironmentalEnd),
        linearFog(cyl, FogRenderDistanceStart, FogRenderDistanceEnd)) * FogColor.a;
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

vec2 rainRipples(vec2 xz, float time) {
    vec2 g = xz * 2.0;
    vec2 id = floor(g);
    vec2 f = fract(g) - 0.5;
    vec2 acc = vec2(0.0);
    for (int j = -1; j <= 1; j++) {
        for (int i = -1; i <= 1; i++) {
            vec2 cell = id + vec2(i, j);
            vec4 h = texelFetch(NoiseSampler, ivec2(mod(cell, 256.0)), 0);
            vec2 o = f - (vec2(i, j) + (h.xy - 0.5) * 0.6);
            float period = 0.8 + h.z * 0.9;
            float t = fract(time / period + h.w);
            float d = length(o);
            float r = t * 0.75;
            float ring = exp(-pow((d - r) / 0.055, 2.0)) * (1.0 - t) * (1.0 - t);
            acc += o / max(d, 1.0e-3) * sin((d - r) * 70.0) * ring;
        }
    }
    return acc * 0.34;
}

vec3 skyColor(vec3 r) {
    // at night the real sky is almost black: puddles reflecting it went black too, so the reflected sky
    // never drops below a dim moonlit blue (brighter while FullBright lights the ground)
    vec3 horizon = max(FogColor.rgb, Ambient.rgb * 0.85);
    vec3 top = max(SkyColor.rgb, Ambient.rgb);
    vec3 col = mix(horizon, top, smoothstep(0.0, 0.45, r.y));
    return mix(horizon * 0.6, col, smoothstep(-0.25, 0.02, r.y));
}

vec3 reflection(vec3 origin, vec3 dirView, vec3 dirWorld, float jitter, out float hit) {
    hit = 0.0;
    int steps = int(March.x);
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
                return mix(skyColor(dirWorld), c, hit);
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
            return mix(skyColor(dirWorld), texture(SceneSampler, uv).rgb, k);
        }
    }
    return skyColor(dirWorld);
}

void main() {
    ivec2 px = ivec2(gl_FragCoord.xy);
    vec4 scene = texelFetch(SceneSampler, px, 0);
    float d = depthAt(px);
    if (d >= 1.0) {
        discard;
    }
    vec3 p = viewAt(vec2(px) + 0.5, d);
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
    vec3 nw = mat3(InvView) * n;
    if (nw.y < 0.8) {
        discard;
    }
    vec3 rel = mat3(InvView) * p;
    float dist = length(rel);
    float fade = 1.0 - smoothstep(March.y * 0.7, March.y, dist);
    if (fade <= 0.0) {
        discard;
    }
    vec3 local = CamFrac.xyz + rel;
    float fluid = 0.0;
    if (Height.w > 0.5) {
        ivec2 col = ivec2(floor(local.xz)) - ivec2(Height.xy);
        if (col.x >= 0 && col.y >= 0 && col.x < int(Height.z) && col.y < int(Height.z)) {
            vec4 hm = texelFetch(HeightSampler, col, 0);
            float top = floor(hm.r * 255.0 + 0.5) + floor(hm.g * 255.0 + 0.5) * 256.0 - 64.0 - CamBlock.y;
            if (SkyColor.w > 0.5 && local.y < top - 0.55) {
                discard;
            }
            fluid = hm.b > 0.5 && abs(local.y - top) < 0.35 ? 1.0 : 0.0;
        }
    }
    float w = Wet.x * fade;
    if (w <= 0.001 && fluid < 0.5) {
        discard;
    }
    vec2 wxz = CamBlock.xz + local.xz;
    float time = CamBlock.w;

    float pn = smoothstep(0.25, 0.75, puddleNoise(wxz));
    float cover = clamp(Wet.y * (0.35 + 0.65 * Wet.x), 0.0, 1.0);
    float puddle = smoothstep(1.0 - cover, 1.0 - cover + 0.07, pn) * step(0.001, cover) * fade;

    float print = 0.0;
    vec2 ripple = vec2(0.0);
    vec3 pb = rel - PrintBound.xyz;
    if (March.z > 0.5 && dot(pb, pb) < PrintBound.w * PrintBound.w) {
        for (int i = 0; i < 32; i++) {
            if (float(i) >= March.z) {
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
                float ring = exp(-pow((rd - r) / 0.1, 2.0)) * (1.0 - age / 1.6);
                ripple += o.xz / max(rd, 1.0e-3) * sin((rd - r) * 30.0) * ring * 0.35 * pdir.w;
            }
            vec2 fw = pdir.xy;
            vec2 lc = vec2(dot(o.xz, vec2(-fw.y, fw.x)) * pdir.z, dot(o.xz, fw));
            float sd = soleSdf(lc);
            float life = 1.0 - smoothstep(March.w * 0.35, March.w, age);
            print = max(print, (1.0 - smoothstep(-0.012, 0.012, sd)) * life * pdir.w);
        }
    }

    float water = max(puddle * (1.0 - 0.8 * print), fluid);
    if (CamFrac.w > 0.001) {
        ripple += rainRipples(wxz, time) * CamFrac.w;
    }
    vec2 wave = vec2(vnoise(wxz * 3.0 + time * 0.35) - 0.5, vnoise(wxz * 3.0 + 91.0 - time * 0.3) - 0.5) * 0.03;
    vec2 tilt = (ripple + wave) * max(water, 0.25);
    vec3 N = normalize(vec3(-tilt.x, 1.0, -tilt.y));

    float fogK = vanillaFog(rel);
    vec3 base = fogK < 0.97 ? (scene.rgb - FogColor.rgb * fogK) / (1.0 - fogK) : scene.rgb;
    base = clamp(base, 0.0, 1.0);

    float lum = dot(base, vec3(0.2126, 0.7152, 0.0722));
    float dark = clamp(Wet.w * w * (0.75 + 0.35 * puddle) + print * 0.24 * w, 0.0, 0.85) * (1.0 - fluid);
    vec3 wetBase = mix(vec3(lum), base, 1.0 + 0.3 * dark) * (1.0 - 0.6 * dark);

    vec3 V = normalize(rel);
    vec3 R = reflect(V, N);
    float cosT = max(dot(-V, N), 0.0);
    float fresnel = 0.02 + 0.98 * pow(1.0 - cosT, 5.0);

    float strength = Wet.z * (water * mix(fresnel, 1.0, 0.3 * (1.0 - fluid) + 0.1) + (1.0 - water) * w * fresnel * 0.55);
    strength = clamp(strength, 0.0, 1.0);
    if (strength < 0.003) {
        vec3 c = mix(wetBase, FogColor.rgb, fogK);
        fragColor = vec4(c, scene.a);
        return;
    }
    float hit = 0.0;
    vec3 refl;
    if (water > 0.02 && March.x > 0.5) {
        refl = reflection(p + mat3(View) * N * 0.03, mat3(View) * R, R, ign(gl_FragCoord.xy), hit);
    } else {
        refl = skyColor(R);
    }
    float glint = pow(max(dot(R, Sun.xyz), 0.0), mix(260.0, 3200.0, water)) * Sun.w * (1.0 - hit) * mix(0.5, 3.0, water);
    refl += SunColor.rgb * glint;
    // a reflection is never a black hole in the ground: at least a dim copy of the surface itself
    refl = max(refl, base * 0.45 + Ambient.rgb * 0.25);

    vec3 c = mix(wetBase, refl, strength);
    c = mix(c, FogColor.rgb, fogK);
    fragColor = vec4(c, scene.a);
}
