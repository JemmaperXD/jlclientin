#version 330

uniform sampler2D DepthSampler;
uniform sampler2D CloudNoise;
uniform sampler2D CloudWeather;
uniform sampler2D HeightSampler;

in vec2 texCoord;
flat in mat4 invProj;

out vec4 fragColor;

#jldlc_include "cloud_lib.glsl"

float shoulder(float x) {
    const float k = 0.72;
    return x < k ? x : k + (1.0 - k) * (1.0 - exp(-(x - k) / (1.0 - k)));
}

float terrainLit(vec3 rel, vec3 L, vec3 side) {
    if (Height.w < 0.5) {
        return 1.0;
    }
    vec3 local = CamBlock.xyz + rel + side;
    float top = groundTop(local.xz);
    if (top > -1.0e5 && local.y < top - 0.2) {
        return 0.0;
    }
    float lit = 1.0;
    float s = 1.2;
    for (int i = 0; i < 7; i++) {
        vec3 q = local + L * s;
        float tq = groundTop(q.xz);
        if (tq > -1.0e5) {
            lit *= smoothstep(-0.9, 0.3, q.y - tq);
        }
        s *= 1.72;
    }
    return lit;
}

vec3 shafts(vec3 dir, float sceneDist, float jitter, vec3 cam) {
    if (Shafts.x <= 0.001 || SunDir.w <= 0.001) {
        return vec3(0.0);
    }
    vec3 L = SunDir.xyz;
    float reach = min(sceneDist, Shafts.y);
    float cv[4];
    for (int k = 0; k < 4; k++) {
        cv[k] = exp(-shadowDepth(cam + dir * (reach * (float(k) + 0.5) / 4.0), 1) * EXT);
    }
    int n = int(March.z);
    float acc = 0.0;
    float prev = 0.0;
    for (int i = 0; i < 48; i++) {
        if (i >= n) {
            break;
        }
        float x1 = float(i + 1) / float(n);
        float t1 = reach * x1 * x1;
        float xs = (float(i) + jitter) / float(n);
        float ts = reach * xs * xs;
        float dt = t1 - prev;
        prev = t1;
        vec3 rel = dir * ts;
        float sigma = Shafts.z * exp(-max(cam.y + rel.y - 62.0, 0.0) / 90.0);
        float h = fract(jitter * 7.13 + float(i) * 0.618034);
        vec3 side = vec3(h - 0.5, 0.0, fract(h * 3.7 + 0.31) - 0.5) * 0.9;
        float vis = terrainLit(rel, L, side);
        float ck = clamp(ts / reach * 4.0 - 0.5, 0.0, 3.0);
        int c0 = int(floor(ck));
        vis *= mix(cv[c0], cv[min(c0 + 1, 3)], ck - float(c0));
        acc += vis * sigma * dt;
    }
    float mu = dot(dir, L);
    float phase = mix(hgN(mu, 0.75) * 0.06, 1.0, 0.12);
    return SunColor.rgb * SunDir.w * acc * phase * Shafts.x;
}

void main() {
    ivec2 lp = ivec2(gl_FragCoord.xy);
    ivec2 fp = min(ivec2(floor((vec2(lp) + Jitter.xy) * Target.zw / Target.xy)), ivec2(Target.zw) - 1);
    float depth = texelFetch(DepthSampler, fp, 0).r;
    vec2 fullPixel = vec2(fp) + 0.5;
    vec3 dir = viewDir(fullPixel);
    float sceneDist = sceneDistance(fullPixel, depth);
    float jitter = fract(ign(gl_FragCoord.xy) + Frame.x * 0.6180339);
    vec3 cam = Camera.xyz;

    vec3 shaft = shafts(dir, sceneDist, jitter, cam);

    vec3 col = vec3(0.0);
    float T = 1.0;
    float t0;
    float t1;
    float far = 12000.0;
    bool below = cam.y < Layer.x;
    if (Layer.z > 0.001 && slab(cam, dir, t0, t1)) {
        t1 = min(min(t1, sceneDist), far);
        float seg = t1 - t0;
        if (seg > 0.5) {
            vec3 L = SunDir.xyz;
            float mu = dot(dir, L);
            float day = Frame.w;
            vec3 sky = max(SkyColor.rgb, vec3(0.025, 0.03, 0.045));
            float skyL = dot(sky, vec3(0.2126, 0.7152, 0.0722));
            vec3 ambTop = mix(sky, vec3(skyL), 0.3) * (0.62 + 0.18 * day) + vec3(0.02, 0.022, 0.03) * SkyColor.w;
            vec3 ambBottom = mix(mix(FogColor.rgb, sky, 0.4), vec3(skyL), 0.4) * 0.3 * (1.0 - 0.35 * Camera.w);
            vec3 sunCol = SunColor.rgb * SunDir.w * 1.6;
            int maxSteps = int(March.x);
            float grow = Jitter.z;
            float minStep = max(3.0, seg / float(maxSteps) * 0.25);
            float dt = max(minStep, min(t0 * grow, 40.0));
            float t = t0 + dt * jitter;
            float detailFar = Look.z;
            float distSum = 0.0;
            float wSum = 0.0;
            int lightSteps = int(March.y);
            int empty = 0;
            for (int i = 0; i < 256; i++) {
                if (t >= t1 || T < 0.015 || i >= maxSteps * 2) {
                    break;
                }
                dt = max(minStep, min(t * grow, 40.0));
                vec3 p = cam + dir * t;
                vec2 w = weather(p.xz, 1.0 - smoothstep(700.0, 1800.0, t));
                float lod = smoothstep(detailFar * 0.5, detailFar, t);
                float d = cloudShape(p, w, lod);
                if (d <= 0.0) {
                    empty++;
                    t += dt * (empty > 2 ? 2.0 : 1.0);
                    continue;
                }
                if (empty > 2) {
                    t -= dt;
                    empty = 0;
                    continue;
                }
                empty = 0;
                float hf = (p.y - Layer.x) / (Layer.y - Layer.x);
                float od = 0.0;
                float s = 0.0;
                float len = 3.0;
                float lj = fract(jitter * 5.31 + float(i) * 0.7548777);
                for (int k = 0; k < 6; k++) {
                    if (k >= lightSteps) {
                        break;
                    }
                    od += cloudShape(p + L * (s + len * lj), w, k < 2 ? lod : 1.0) * len;
                    s += len;
                    len *= 1.85;
                }
                float sunL = 0.0;
                float a = 1.0;
                float b = 1.0;
                float c = 1.0;
                for (int k = 0; k < 3; k++) {
                    sunL += a * exp(-od * EXT * b) * cloudPhase(mu, c);
                    a *= 0.5;
                    b *= 0.35;
                    c *= 0.5;
                }
                float powder = 1.0 - 0.55 * exp(-d * 9.0);
                vec3 amb = mix(ambBottom, ambTop, smoothstep(0.0, 1.0, hf)) * (0.55 + 0.45 * powder);
                vec3 S = sunCol * sunL * mix(1.0, powder, 0.6 * (1.0 - max(mu, 0.0))) * 0.62 + amb;
                float sig = d * EXT;
                float ts = exp(-sig * dt);
                float wt = T * (1.0 - ts);
                col += S * wt;
                distSum += t * wt;
                wSum += wt;
                T *= ts;
                t += dt;
            }
            if (wSum > 1.0e-4) {
                float alpha = 1.0 - T;
                vec3 c = col / max(alpha, 1.0e-4);
                c = vec3(shoulder(c.r), shoulder(c.g), shoulder(c.b));
                float avg = distSum / wSum;
                float haze = 1.0 - exp(-avg / Look.y);
                vec3 hazeCol = mix(FogColor.rgb, sky, 0.25);
                c = mix(c, hazeCol, haze * 0.85);
                float fade = below ? smoothstep(0.0, 0.07, dir.y) : 1.0 - smoothstep(Look.y, far, avg);
                alpha *= fade;
                col = c * alpha;
                T = 1.0 - alpha;
            }
        }
    }
    vec3 outCol = shaft + col;
    float n = (fract(ign(gl_FragCoord.xy + vec2(17.0, 31.0)) + Frame.x * 0.7548777) - 0.5) / 255.0;
    fragColor = vec4(outCol * 0.5 + n, 1.0 - T + n);
}
