// Animated skies, shared by sky.fsh (the world's sky) and wall_sky.fsh / wall_photo.fsh (menu
// wallpapers). Pulled in by Shaders' own "#jldlc_include" (the file has no #version).
//
// skyColor(dir, style, time, c1, c2, octaves, stars): dir = normalized world direction, y up.
// Styles: 1 Aurora, 2 Nebula, 3 Galaxy, 4 Sunset, 5 Clouds.

float hash21(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

vec2 hash22(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973));
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.xx + p3.yz) * p3.zy);
}

float hash31(vec3 p3) {
    p3 = fract(p3 * 0.1031);
    p3 += dot(p3, p3.zyx + 31.32);
    return fract((p3.x + p3.y) * p3.z);
}

vec3 hash33(vec3 p3) {
    p3 = fract(p3 * vec3(0.1031, 0.1030, 0.0973));
    p3 += dot(p3, p3.yxz + 33.33);
    return fract((p3.xxy + p3.yxx) * p3.zyx);
}

// Lattice values come from an integer hash: a float one gives the same corner slightly different
// values in neighbouring cells on some drivers (each inlined copy is rounded its own way), and the
// noise then breaks along cell faces — dark wedges with a sharp edge in the sky.
float latticeHash(ivec3 p) {
    uint h = uint(p.x) * 0x8da6b343u + uint(p.y) * 0xd8163841u + uint(p.z) * 0xcb1ab31fu;
    h ^= h >> 15;
    h *= 0x2c1b3c6du;
    h ^= h >> 12;
    h *= 0x297a2d39u;
    h ^= h >> 15;
    return float(h >> 8) * (1.0 / 16777216.0);
}

float valueNoise(vec3 x) {
    ivec3 p = ivec3(floor(x));
    vec3 f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    float a = latticeHash(p);
    float b = latticeHash(p + ivec3(1, 0, 0));
    float c = latticeHash(p + ivec3(0, 1, 0));
    float d = latticeHash(p + ivec3(1, 1, 0));
    float e = latticeHash(p + ivec3(0, 0, 1));
    float g = latticeHash(p + ivec3(1, 0, 1));
    float h = latticeHash(p + ivec3(0, 1, 1));
    float i = latticeHash(p + ivec3(1, 1, 1));
    return mix(mix(mix(a, b, f.x), mix(c, d, f.x), f.y), mix(mix(e, g, f.x), mix(h, i, f.x), f.y), f.z);
}

float fbm(vec3 p, int octaves) {
    float amp = 0.5;
    float sum = 0.0;
    float norm = 0.0;
    for (int i = 0; i < octaves; i++) {
        sum += amp * valueNoise(p);
        norm += amp;
        p = p * 2.03 + vec3(11.7, 5.3, 8.1);
        amp *= 0.5;
    }
    return sum / norm;
}

vec3 rotY(vec3 d, float a) {
    float c = cos(a);
    float s = sin(a);
    return vec3(c * d.x + s * d.z, d.y, -s * d.x + c * d.z);
}

// Stars live in the cells of a 3D grid; the ones the unit sphere passes through are seen.
float starLayer(vec3 d, float scale, float density, float t) {
    vec3 p = d * scale;
    vec3 id = floor(p);
    vec3 h = hash33(id);
    if (hash31(id + 17.3) > density) {
        return 0.0;
    }
    vec3 f = fract(p) - 0.5;
    float dist = length(f - (h - 0.5) * 0.6);
    float size = 0.05 + 0.09 * h.x * h.x;
    float twinkle = 0.62 + 0.38 * sin(t * (1.2 + h.y * 3.0) + h.z * 40.0);
    return (1.0 - smoothstep(0.0, size, dist)) * twinkle * (0.45 + 0.55 * h.z);
}

float stars(vec3 d, float t, float amount) {
    if (amount <= 0.0) {
        return 0.0;
    }
    return (starLayer(d, 55.0, 0.6, t) + 0.6 * starLayer(d, 115.0, 0.5, t * 1.3)) * amount;
}

// One shooting star every few seconds, somewhere above the horizon.
float meteor(vec3 d, float t) {
    float slot = floor(t / 4.5);
    float travel = fract(t / 4.5) * 3.0;
    if (travel > 1.0) {
        return 0.0;
    }
    vec3 r = hash33(vec3(slot, 3.7, 9.1));
    float az = r.x * 6.2832;
    vec3 from = normalize(vec3(cos(az), 0.35 + 0.5 * r.y, sin(az)));
    vec3 along = normalize(cross(from, vec3(0.3, 1.0, -0.2)) - vec3(0.0, 0.3 + 0.5 * r.z, 0.0));
    vec3 head = normalize(from + along * travel * 0.5);
    vec3 tail = normalize(from + along * max(0.0, travel - 0.3) * 0.5);
    vec3 ab = head - tail;
    float k = clamp(dot(d - tail, ab) / max(dot(ab, ab), 1.0e-5), 0.0, 1.0);
    float dist = length(d - (tail + ab * k));
    return (1.0 - smoothstep(0.0, 0.0045, dist)) * k * k * sin(travel * 3.1416);
}

// Violet dusk with a drifting luminous haze and thin curtains of light.
vec3 skyAurora(vec3 d, float t, vec3 c1, vec3 c2, int octaves, float starAmount) {
    float h = d.y;
    vec3 zenith = c1 * 0.4 + vec3(0.015, 0.0, 0.05);
    vec3 horizon = mix(c1, c2, 0.55) * 0.95;
    vec3 col = mix(horizon, zenith, smoothstep(-0.1, 0.85, h));

    vec3 p = d * 1.7 + vec3(t * 0.021, t * 0.006, -t * 0.014);
    vec3 warp = vec3(fbm(p * 1.3 + 7.1, 2), 0.0, fbm(p * 1.3 - 3.7, 2));
    float n = fbm(p + 0.8 * warp, octaves);
    col *= 0.78 + 0.4 * smoothstep(0.2, 0.7, n);
    col += mix(c2, vec3(1.0, 0.9, 1.0), 0.35) * smoothstep(0.45, 0.85, n) * 0.5;

    vec2 a = normalize(d.xz + vec2(1.0e-5));
    float r1 = valueNoise(vec3(a * 6.0, t * 0.05));
    float r2 = valueNoise(vec3(a * 19.0 + 4.0, t * 0.09 + h * 0.6));
    float r3 = valueNoise(vec3(a * 47.0 - 9.0, t * 0.13));
    float rays = pow(r1, 3.0) * 1.6 * (0.35 + 0.65 * r2) + pow(r2 * r3, 2.0) * 1.4;
    float band = smoothstep(-0.02, 0.22, h) * (1.0 - smoothstep(0.45, 0.98, h));
    col += mix(c2, vec3(1.0), 0.45) * rays * band * 0.5;

    col += vec3(1.0) * stars(d, t, starAmount) * smoothstep(0.2, 0.75, h) * 0.6;
    return col;
}

// Deep space: two clouds of glowing gas folded into each other, dark dust, stars.
vec3 skyNebula(vec3 d0, float t, vec3 c1, vec3 c2, int octaves, float starAmount) {
    vec3 d = rotY(d0, t * 0.008);
    vec3 col = vec3(0.012, 0.014, 0.035) + c1 * 0.035;
    vec3 p = d * 1.5;
    vec3 warp = vec3(fbm(p + vec3(0.0, t * 0.015, 0.0), 2), fbm(p + 5.2, 2),
        fbm(p - 9.1 + vec3(t * 0.012, 0.0, 0.0), 2)) - 0.5;
    float n1 = fbm(p + warp * 1.6, octaves);
    float n2 = fbm(p * 1.8 - warp * 1.2 + 11.0, octaves);
    float g1 = smoothstep(0.38, 0.85, n1);
    float g2 = smoothstep(0.45, 0.9, n2);
    col += c1 * g1 * 0.85;
    col += c2 * g2 * 0.75;
    col += mix(c1, c2, 0.5) * g1 * g2 * 0.8 + vec3(1.0, 0.95, 1.0) * pow(g1 * g2, 2.0) * 0.9;
    float dust = smoothstep(0.5, 0.8, fbm(p * 2.6 + warp + 3.0, 2));
    col *= 1.0 - 0.5 * dust * (1.0 - g2);
    col += vec3(0.9, 0.95, 1.0) * stars(d, t, starAmount) * (1.0 - 0.6 * g1);
    return col;
}

// A clear night: the Milky Way across the sky, slowly turning, with shooting stars.
vec3 skyGalaxy(vec3 d0, float t, vec3 c1, vec3 c2, int octaves, float starAmount) {
    vec3 d = rotY(d0, t * 0.012);
    vec3 col = vec3(0.008, 0.012, 0.03) + c1 * 0.035 * (1.0 - d0.y * 0.5);
    float lat = dot(d, normalize(vec3(0.42, 0.55, 0.72)));
    float band = exp(-lat * lat * 9.0);
    float detail = fbm(d * 3.2 + 4.0, octaves);
    float lanes = smoothstep(0.48, 0.72, fbm(d * 6.5 - 2.0, 3));
    vec3 milk = mix(c1, c2, detail) * (0.22 + 0.75 * detail * detail);
    col += milk * band * (1.0 - 0.7 * lanes * band);
    col += vec3(1.0, 0.9, 0.8) * pow(band, 6.0) * detail * 0.18;
    float s = stars(d, t, starAmount) + starLayer(d, 170.0, 0.5, t) * band * 0.9 * starAmount;
    col += vec3(0.92, 0.95, 1.0) * s * (1.0 + band);
    col += vec3(0.85, 0.92, 1.0) * meteor(d0, t) * min(1.0, starAmount);
    return col;
}

// The sun on the horizon, clouds lit from below.
vec3 skySunset(vec3 d, float t, vec3 c1, vec3 c2, int octaves, float starAmount) {
    float h = d.y;
    vec3 sunDir = normalize(vec3(0.0, 0.07, -1.0));
    float sd = max(dot(d, sunDir), 0.0);
    vec3 top = vec3(0.07, 0.08, 0.24) + c2 * 0.06;
    vec3 col = mix(c1 * 1.05 + vec3(0.1, 0.06, 0.0), c2 * 0.85, smoothstep(0.0, 0.28, h));
    col = mix(col, top, smoothstep(0.18, 0.8, h));
    // away from the sun the sky is cooler and darker
    float side = 0.5 - 0.5 * normalize(d.xz + vec2(1.0e-5)).y;
    col *= 0.62 + 0.38 * mix(side, 1.0, smoothstep(0.3, 0.9, h));
    col += c1 * pow(sd, 6.0) * 0.5 + vec3(1.0, 0.85, 0.6) * pow(sd, 48.0) * 0.55;
    col += vec3(1.0, 0.95, 0.85) * smoothstep(0.9990, 0.9996, sd) * 1.2;

    vec2 uv = d.xz / (h + 0.22);
    vec3 cp = vec3(uv * 0.55 + vec2(t * 0.012, t * 0.004), t * 0.01);
    float dens = fbm(cp, octaves);
    float lit = fbm(cp + vec3(sunDir.xz * 0.35, 0.0), 2);
    float cloud = smoothstep(0.43, 0.62, dens) * smoothstep(0.0, 0.14, h);
    float glow = clamp((dens - lit) * 3.0 + 0.45, 0.0, 1.0) * (0.45 + 0.55 * sqrt(sd));
    vec3 cc = mix(vec3(0.24, 0.13, 0.30) + c2 * 0.10, c1 * 1.15 + vec3(0.25, 0.15, 0.1), glow);
    col = mix(col, cc, cloud * 0.9);
    col += vec3(1.0) * stars(d, t, starAmount) * smoothstep(0.45, 0.9, h) * (1.0 - cloud) * 0.5;
    return col;
}

// A bright day: tall white clouds sailing over a clean blue.
vec3 skyClouds(vec3 d, float t, vec3 c1, vec3 c2, int octaves) {
    float h = d.y;
    vec3 sunDir = normalize(vec3(0.45, 0.62, -0.64));
    float sd = max(dot(d, sunDir), 0.0);
    vec3 col = mix(mix(c1, c2, 0.62), c1 * 0.62 + vec3(0.0, 0.02, 0.08), smoothstep(0.0, 0.75, h));
    col += c2 * pow(sd, 10.0) * 0.18 + vec3(1.0, 0.97, 0.9) * pow(sd, 220.0) * 0.9;

    vec2 uv = d.xz / (h + 0.18);
    vec3 cp = vec3(uv * 0.55 + vec2(t * 0.016, t * 0.005), t * 0.008);
    float dens = fbm(cp, octaves + 1);
    float toSun = fbm(cp + vec3(sunDir.xz * 0.22, 0.0), 3);
    float cloud = smoothstep(0.45, 0.57, dens) * smoothstep(0.0, 0.12, h);
    float shade = clamp((dens - toSun) * 5.0 + 0.6, 0.0, 1.0);
    vec3 cc = mix(c1 * 0.5 + vec3(0.30, 0.32, 0.40), c2, shade);
    cc = mix(c2, cc, smoothstep(0.45, 0.68, dens)); // thin edges stay bright
    return mix(col, cc, cloud * 0.95);
}

vec3 skyColor(vec3 dir, int style, float t, vec3 c1, vec3 c2, int octaves, float starAmount) {
    // under the horizon: the same sky folded back, flatter and dimmer (seen from a height, the void)
    float below = max(-dir.y, 0.0);
    vec3 d = normalize(vec3(dir.x, dir.y < 0.0 ? -dir.y * 0.4 : dir.y, dir.z));
    vec3 col;
    if (style == 2) {
        col = skyNebula(d, t, c1, c2, octaves, starAmount);
    } else if (style == 3) {
        col = skyGalaxy(d, t, c1, c2, octaves, starAmount);
    } else if (style == 4) {
        col = skySunset(d, t, c1, c2, octaves, starAmount);
    } else if (style == 5) {
        col = skyClouds(d, t, c1, c2, octaves);
    } else {
        col = skyAurora(d, t, c1, c2, octaves, starAmount);
    }
    return col * (1.0 - 0.5 * smoothstep(0.0, 0.6, below));
}

float skyDither(vec2 pixel) {
    return (fract(52.9829189 * fract(dot(pixel, vec2(0.06711056, 0.00583715)))) - 0.5) / 255.0;
}
