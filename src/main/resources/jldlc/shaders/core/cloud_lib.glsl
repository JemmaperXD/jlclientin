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

layout(std140) uniform JldlcCloud {
    vec4 Target;
    vec4 Frame;
    mat4 InvView;
    mat4 PrevView;
    vec4 CamDelta;
    vec4 Camera;
    vec4 SunDir;
    vec4 SunColor;
    vec4 SkyColor;
    vec4 Layer;
    vec4 Wind;
    vec4 Shafts;
    vec4 Look;
    vec4 Height;
    vec4 CamBlock;
    vec4 March;
    vec4 Jitter;
};

const float EXT = 0.075;
const float PI4 = 12.566371;

float ign(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

float remap(float v, float a, float b, float c, float d) {
    return c + (v - a) / (b - a) * (d - c);
}

vec4 noise3(vec3 v) {
    v = mod(v, 64.0);
    float z = v.z - 0.5;
    float zf = fract(z);
    float z0 = mod(floor(z), 64.0);
    float z1 = mod(z0 + 1.0, 64.0);
    vec2 a = (vec2(mod(z0, 8.0), floor(z0 / 8.0)) * 66.0 + 1.0 + v.xy) / 528.0;
    vec2 b = (vec2(mod(z1, 8.0), floor(z1 / 8.0)) * 66.0 + 1.0 + v.xy) / 528.0;
    return mix(textureLod(CloudNoise, a, 0.0), textureLod(CloudNoise, b, 0.0), zf);
}

vec4 noise2(vec2 v, float slice) {
    v = mod(v, 64.0);
    vec2 a = (vec2(mod(slice, 8.0), floor(slice / 8.0)) * 66.0 + 1.0 + v) / 528.0;
    return textureLod(CloudNoise, a, 0.0);
}

vec2 weather(vec2 xz, float small) {
    vec4 warp = noise2(xz / 8.0, 23.0);
    vec2 wxz = xz + vec2(warp.r - 0.5, warp.g - 0.48) * vec2(90.0, 180.0);
    vec4 w = textureLod(CloudWeather, wxz / 2048.0, 0.0);
    float big = noise2(xz / 128.0, 11.0).r;
    float cov = clamp(Layer.z + (w.g - 0.5) * 0.7 + (big - 0.5) * 0.35 + Camera.w * 0.6, 0.0, 1.0);
    float b = max(w.r, w.a * 0.85 * small);
    float m = clamp((b - (1.0 - cov)) / max(cov, 0.05), 0.0, 1.0);
    float tall = clamp(0.35 + 0.65 * w.b + Camera.w * 0.25, 0.0, 1.0);
    return vec2(m, tall);
}

float cloudShape(vec3 p, vec2 w, float lod) {
    float hf = (p.y - Layer.x) / (Layer.y - Layer.x);
    if (hf <= 0.0 || hf >= 1.0 || w.x <= 0.0) {
        return 0.0;
    }
    float om = 1.0 - w.x;
    float top = w.y * (1.0 - om * om);
    float prof = clamp(1.0 - hf / max(top, 1.0e-3), 0.0, 1.0) * smoothstep(0.0, 0.09, hf);
    if (prof <= 0.0) {
        return 0.0;
    }
    float core = sqrt(prof * w.x);
    vec2 xz = p.xz + Wind.zw * (hf * 40.0);
    float y = (p.y - Layer.x) / 8.0;
    vec4 nb = noise3(vec3(xz / 8.0, y + Frame.z));
    float low = nb.g * 0.625 + nb.b * 0.25 + nb.a * 0.125;
    float n = clamp((nb.r * 0.65 + clamp((low - 0.48) * 2.0 + 0.5, 0.0, 1.0) * 0.35 - 0.5) * 1.55 + 0.5, 0.0, 1.0);
    float d = clamp((n - (1.0 - core)) / core * 1.6, 0.0, 1.0);
    if (d <= 0.0) {
        return 0.0;
    }
    if (lod < 1.0) {
        vec4 q = noise3(vec3(xz / 2.0, y * 4.0 + Frame.z * 4.0));
        float hi = q.g * 0.625 + q.b * 0.25 + q.a * 0.125;
        hi = mix(hi, 1.0 - hi, smoothstep(0.15, 0.35, hf));
        float k = 0.45 * (1.0 - lod);
        d = clamp((d - hi * k) / (1.0 - k), 0.0, 1.0);
    }
    return d * Layer.w;
}

float cloudDensity(vec3 p, float lod) {
    return cloudShape(p, weather(p.xz, 1.0), lod);
}

float hgN(float mu, float g) {
    float g2 = g * g;
    return (1.0 - g2) / pow(max(1.0 + g2 - 2.0 * g * mu, 1.0e-4), 1.5);
}

float cloudPhase(float mu, float k) {
    return mix(hgN(mu, 0.62 * k), hgN(mu, -0.25 * k), 0.38);
}

bool slab(vec3 o, vec3 dir, out float t0, out float t1) {
    t0 = 0.0;
    t1 = 0.0;
    float lo = Layer.x;
    float hi = Layer.y;
    if (abs(dir.y) < 1.0e-5) {
        if (o.y <= lo || o.y >= hi) {
            return false;
        }
        t1 = 1.0e9;
        return true;
    }
    float a = (lo - o.y) / dir.y;
    float b = (hi - o.y) / dir.y;
    t0 = max(min(a, b), 0.0);
    t1 = max(a, b);
    return t1 > t0;
}

float shadowDepth(vec3 p, int samples) {
    vec3 L = SunDir.xyz;
    if (L.y < 0.02 || Layer.z <= 0.001) {
        return 0.0;
    }
    float od = 0.0;
    for (int i = 0; i < 3; i++) {
        if (i >= samples) {
            break;
        }
        float h = mix(Layer.x, Layer.y, 0.1 + 0.3 * (float(i) + 0.5) / float(samples));
        float t = (h - p.y) / L.y;
        if (t < 0.0) {
            continue;
        }
        od += cloudDensity(p + L * t, 1.0);
    }
    return od / float(samples) * (Layer.y - Layer.x) * 0.3 / max(L.y, 0.3);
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

float groundTop(vec2 xz) {
    vec4 hm;
    if (!column(xz, hm)) {
        return -1.0e6;
    }
    return floor(hm.r * 255.0 + 0.5) + floor(hm.g * 255.0 + 0.5) * 256.0 - 64.0 - CamBlock.w;
}

vec3 viewDir(vec2 fullPixel) {
    vec2 ndc = fullPixel / Target.zw * 2.0 - 1.0;
    vec4 v = invProj * vec4(ndc, 0.0, 1.0);
    return normalize(mat3(InvView) * (v.xyz / v.w));
}

float linearDepth(float depth) {
    float z = depth * 2.0 - 1.0;
    return ProjMat[3][2] / (z + ProjMat[2][2]);
}

float sceneDistance(vec2 fullPixel, float depth) {
    if (depth >= 1.0) {
        return 1.0e7;
    }
    vec2 ndc = fullPixel / Target.zw * 2.0 - 1.0;
    vec4 v = invProj * vec4(ndc, depth * 2.0 - 1.0, 1.0);
    return length(v.xyz / v.w);
}
