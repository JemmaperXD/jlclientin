const vec3 FLASH_TINT = vec3(0.78, 0.83, 1.0);
const float DECK_UNIT = 240.0;

float ign(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

float vnoise(vec2 x) {
    vec2 p = floor(x);
    vec2 f = fract(x);
    f = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
    return textureLod(NoiseSampler, (mod(p, 256.0) + f + 0.5) / 256.0, 0.0).r;
}

float fbm(vec2 p, float fp, int octaves) {
    float sum = 0.0;
    float norm = 0.0;
    float amp = 1.0;
    for (int i = 0; i < 8; i++) {
        if (i >= octaves) {
            break;
        }
        float keep = 1.0 - smoothstep(0.25, 0.7, fp);
        sum += mix(0.5, vnoise(p), keep) * amp;
        norm += amp;
        p = mat2(2.0, -1.0, 1.0, 2.0) * p + vec2(37.0, 17.0);
        fp *= 2.236;
        amp *= 0.5;
    }
    return sum / norm;
}

float ridged(vec2 p, float fp, int octaves) {
    float sum = 0.0;
    float norm = 0.0;
    float amp = 1.0;
    for (int i = 0; i < 8; i++) {
        if (i >= octaves) {
            break;
        }
        float keep = 1.0 - smoothstep(0.25, 0.7, fp);
        float n = 1.0 - abs(vnoise(p) * 2.0 - 1.0);
        sum += mix(0.62, n, keep) * amp;
        norm += amp;
        p = mat2(2.0, -1.0, 1.0, 2.0) * p + vec2(37.0, 17.0);
        fp *= 2.236;
        amp *= 0.55;
    }
    return sum / norm;
}

float shapeAt(vec2 p, float fp, int octaves) {
    float r = ridged(p, fp, octaves);
    float f = fbm(mat2(1.0, 1.0, -1.0, 1.0) * p + 7.0, fp * 1.414, octaves);
    return f * (r + f);
}

vec3 domes(vec2 p) {
    vec2 id = floor(p);
    vec2 f = fract(p);
    float wsum = 0.0;
    float hsum = 0.0;
    vec2 gsum = vec2(0.0);
    for (int j = -1; j <= 1; j++) {
        for (int i = -1; i <= 1; i++) {
            vec2 g = vec2(i, j);
            vec4 h = texelFetch(NoiseSampler, ivec2(mod(id + g, 256.0)), 0);
            vec2 u = (f - g - 0.15 - 0.7 * h.xy) / (0.62 + 0.45 * h.z);
            float q = max(1.0 - dot(u, u), 0.0);
            float sq = sqrt(q);
            float z = q * sq * (0.62 + 0.45 * h.z);
            float w = exp(z * 7.0);
            wsum += w;
            hsum += z * w;
            gsum += -3.0 * u * sq * w;
        }
    }
    return vec3(gsum / wsum, hsum / wsum);
}

vec3 cauliflower(vec2 p, float fp, int octaves) {
    vec3 acc = vec3(0.0);
    float amp = 1.0;
    float norm = 0.0;
    for (int i = 0; i < 3; i++) {
        if (i >= octaves) {
            break;
        }
        float keep = 1.0 - smoothstep(0.2, 0.6, fp);
        vec3 d = keep > 0.0 ? domes(p) : vec3(0.0, 0.0, 0.45);
        acc += vec3(d.xy * keep, mix(0.45, d.z, keep)) * amp;
        norm += amp;
        p = mat2(2.0, -1.0, 1.0, 2.0) * p + vec2(13.0, 29.0);
        fp *= 2.236;
        amp *= 0.55;
    }
    return norm > 0.0 ? acc / norm : vec3(0.0, 0.0, 0.45);
}

float stormDay() {
    return Light.x;
}

const float SHELL_R = 180000.0;

float turbulence(vec2 p, float fp, int octaves) {
    float sum = 0.0;
    float norm = 0.0;
    float amp = 1.0;
    for (int i = 0; i < 6; i++) {
        if (i >= octaves) {
            break;
        }
        float keep = 1.0 - smoothstep(0.25, 0.7, fp);
        sum += mix(0.42, abs(vnoise(p) * 2.0 - 1.0), keep) * amp;
        norm += amp;
        p = mat2(2.0, -1.0, 1.0, 2.0) * p + vec2(29.0, 11.0);
        fp *= 2.236;
        amp *= 0.5;
    }
    return sum / norm;
}

vec2 sunAzimuth() {
    float sl = length(SunDir.xz);
    return sl > 1.0e-3 ? SunDir.xz / sl : vec2(0.6, 0.8);
}

vec3 sunGlow(vec3 dir) {
    float sl = length(SunDir.xz);
    if (SunColor.w <= 0.0 || sl < 1.0e-3) {
        return vec3(0.0);
    }
    vec2 h = dir.xz / max(length(dir.xz), 1.0e-4);
    float toward = max(dot(h, SunDir.xz / sl), 0.0);
    float band = 1.0 - smoothstep(-0.03, 0.12, dir.y);
    float tight = 1.0 - smoothstep(-0.02, 0.09, dir.y);
    vec3 amber = mix(SunColor.rgb, vec3(1.0, 0.58, 0.27), 0.55);
    return amber * SunColor.w * (pow(toward, 10.0) * tight * 0.75 + pow(toward, 3.0) * band * 0.22);
}

vec3 airBase() {
    float gloom = Deck.z;
    vec3 dayAir = mix(vec3(0.46, 0.5, 0.56), vec3(0.3, 0.34, 0.41), gloom);
    vec3 nightAir = mix(vec3(0.05, 0.065, 0.09), vec3(0.15, 0.17, 0.2), Light.y);
    return mix(nightAir, dayAir, stormDay());
}

vec3 stormAir(vec3 dir) {
    vec3 c = airBase();
    float y = clamp(dir.y, -0.3, 1.0);
    c *= mix(1.07, 0.88, smoothstep(0.0, 0.3, y)) * mix(0.9, 1.0, smoothstep(-0.3, 0.0, y));
    c += sunGlow(dir);
    c = min(c, vec3(0.9));
    c += FLASH_TINT * FlashInfo.x * 0.12;
    return c;
}

vec4 flashAt(vec3 p) {
    vec3 d = p - Flash.xyz;
    d.y *= 1.6;
    float r = length(d);
    return vec4(FLASH_TINT, Flash.w * (exp(-r / 240.0) * 1.7 + exp(-r / 900.0) * 0.4));
}

vec2 deckAt(float k, vec2 rel) {
    return DeckUV.xy * k + rel * (k / DECK_UNIT);
}

float coverAt(vec2 rel, float fq, int octaves) {
    float m = fbm(deckAt(0.0625, rel) + vec2(3.0, 7.0), fq * 0.0625, octaves);
    return smoothstep(0.4, 0.6, m + (Deck.y - 0.6) * 0.5);
}

float densityAt(vec2 rel, vec2 warp, float fq, int detail) {
    float c = coverAt(rel, fq, 3);
    vec2 qw = deckAt(1.0, rel) + warp;
    float body = fbm(qw * 0.5 + 9.0, fq * 0.5, 2);
    float det = turbulence(qw * 2.0 + 5.0, fq * 2.0, detail);
    float base = clamp(c * 0.72 + body * 0.55 - 0.22, 0.0, 1.0);
    float e = 0.6 * (1.0 - det);
    return clamp((base - e) / max(1.0 - e, 0.2), 0.0, 1.0);
}

vec3 stormSky(vec3 dir, float pixelAngle) {
    float y = dir.y;
    vec3 air = stormAir(dir);
    float H = Deck.x;
    float disc = SHELL_R * SHELL_R * y * y + 2.0 * SHELL_R * H + H * H;
    if (disc <= 0.0) {
        return air;
    }
    float t = -SHELL_R * y + sqrt(disc);
    if (t <= 0.0) {
        return air;
    }
    int quality = int(Counts.w + 0.5);
    float cover = Deck.y;
    float gloom = Deck.z;
    float day = stormDay();
    vec2 rel = dir.xz * t;
    vec3 hit = vec3(rel.x, H, rel.y);
    float cosI = clamp((t + SHELL_R * y) / (SHELL_R + H), 0.03, 1.0);
    float mpp = t * pixelAngle / pow(cosI, 0.75);
    float fq = mpp / DECK_UNIT;

    float C = coverAt(rel, fq, 4);
    vec2 h0 = deckAt(0.5, rel);
    vec2 warp = (vec2(fbm(h0 + vec2(17.0, 5.0), fq * 0.5, 3), fbm(h0 + vec2(2.0, 41.0), fq * 0.5, 3)) - 0.5) * 0.55;
    vec2 qw = deckAt(1.0, rel) + warp;
    float body = fbm(qw * 0.5 + 9.0, fq * 0.5, 3);
    int detail = quality == 0 ? 4 : 5;
    float det = turbulence(qw * 2.0 + 5.0, fq * 2.0, detail);
    float base = clamp(C * 0.72 + body * 0.55 - 0.22, 0.0, 1.0);
    float e = 0.6 * (1.0 - det);
    float dens = clamp((base - e) / max(1.0 - e, 0.2), 0.0, 1.0);
    if (quality > 0) {
        float fqA = t * pixelAngle / cosI / DECK_UNIT;
        float det2 = turbulence(qw * 8.0 + 41.0, fqA * 8.0, 2);
        float band = smoothstep(0.08, 0.3, dens) * (1.0 - smoothstep(0.5, 0.85, dens));
        dens = clamp(dens - (1.0 - det2) * 0.24 * band, 0.0, 1.0);
    }
    dens = smoothstep(0.04, 0.72, dens);

    vec2 ld = normalize(mix(vec2(0.6, 0.8), sunAzimuth(), smoothstep(-0.1, 0.1, SunDir.y)));
    float near = 1.0 - smoothstep(0.4, 2.5, fq * 4.0);
    float taps = dens * 2.4;
    float ahead = dens;
    if (near > 0.0) {
        float sum = 0.0;
        float first = 0.0;
        for (int k = 1; k <= 3; k++) {
            float dk = densityAt(rel + ld * (24.0 * float(k)), warp, fq, 2);
            sum += dk * (1.0 - 0.15 * float(k));
            if (k == 1) {
                first = dk;
            }
        }
        taps = mix(dens * 2.4, sum, near);
        ahead = mix(dens, first, near);
    }
    float tau = dens * 0.6 + taps;
    float E = exp(-tau * 0.95);
    float rim = clamp((dens - ahead) * 2.6 + 0.5, 0.0, 1.0);

    float lam = 1.0;
    float cAo = 1.0;
    float puffy = 0.0;
    float flatK = 1.0 - smoothstep(0.05, 0.5, fq * 4.0);
    if (quality > 0 && flatK > 0.0) {
        vec2 pw = qw * 4.0 + 3.0 + (vec2(fbm(qw + 1.0, fq, 3), fbm(qw + 9.0, fq, 3)) - 0.5) * 0.6;
        vec3 cf = cauliflower(pw, fq * 4.0, quality);
        puffy = (0.4 + 0.6 * smoothstep(0.3, 0.7, fbm(deckAt(0.25, rel) + 31.0, fq * 0.25, 3))) * flatK;
        vec3 nT = normalize(vec3(-cf.x * 0.9, 1.0, -cf.y * 0.9));
        vec3 lT = normalize(vec3(ld.x, 0.65, ld.y));
        lam = clamp(dot(nT, lT), 0.0, 1.0);
        cAo = smoothstep(0.0, 0.55, cf.z);
    }

    vec3 slate = mix(mix(vec3(0.045, 0.056, 0.085), vec3(0.09, 0.1, 0.13), Light.y),
        mix(vec3(0.13, 0.18, 0.25), vec3(0.07, 0.1, 0.16), gloom), day);
    vec3 silver = mix(mix(vec3(0.22, 0.26, 0.35), vec3(0.3, 0.33, 0.38), Light.y),
        mix(vec3(0.9, 0.92, 0.96), vec3(0.8, 0.79, 0.9), gloom), day);
    vec3 upper = mix(mix(vec3(0.1, 0.125, 0.17), vec3(0.2, 0.22, 0.26), Light.y),
        mix(vec3(0.66, 0.7, 0.77), vec3(0.52, 0.55, 0.63), gloom), day);

    float edge = smoothstep(0.08, 0.5, dens);
    float lightness = 0.12 + 0.55 * E + 0.6 * (rim - 0.5) * edge + 0.3 * exp(-dens * 2.0);
    float L = smoothstep(0.0, 1.0, clamp(lightness, 0.0, 1.0));
    vec3 cloud = mix(slate, silver, L) + silver * 0.28 * pow(L, 4.0);
    cloud *= mix(1.0, 0.72, smoothstep(0.6, 1.0, dens) * (1.0 - E));
    float pk = puffy * (0.3 + 0.7 * dens) * 1.1;
    cloud *= mix(1.0, (0.5 + 0.75 * lam) * mix(0.6, 1.0, cAo), pk);
    float H2 = H * 2.6;
    float t2 = -SHELL_R * y + sqrt(max(SHELL_R * SHELL_R * y * y + 2.0 * SHELL_R * H2 + H2 * H2, 0.0));
    vec2 rel2 = dir.xz * t2 + vec2(731.0, -419.0);
    float fq2 = t2 * pixelAngle / pow(max((t2 + SHELL_R * y) / (SHELL_R + H2), 0.03), 0.75) / DECK_UNIT;
    float up = fbm(deckAt(0.25, rel2) + 61.0, fq2 * 0.25, 4) * 0.6 + fbm(deckAt(1.0, rel2) + 13.0, fq2, 4) * 0.4;
    vec3 high = upper * (0.74 + 0.42 * smoothstep(0.3, 0.75, up));
    high = mix(high, air, 1.0 - exp(-t2 / 9000.0));
    float alpha = smoothstep(0.02, 0.32, dens);
    vec3 col = mix(high, cloud, alpha);

    vec2 sxz = sunAzimuth();
    float toward = pow(max(dot(dir.xz / max(length(dir.xz), 1.0e-4), sxz), 0.0), 3.0) * step(1.0e-3, length(SunDir.xz));
    float under = SunColor.w * toward * (1.0 - smoothstep(0.0, 0.3, y)) * 1.6;
    vec3 amber = mix(SunColor.rgb, vec3(1.0, 0.58, 0.27), 0.5);
    col += amber * under * (0.2 + 0.7 * (1.0 - dens)) * (0.45 + 0.75 * E);
    col += sunGlow(dir) * 0.55 * (1.0 - 0.6 * dens);
    float g0 = max(dot(dir, SunDir.xyz), 0.0);
    col += SunColor.rgb * SunDir.w * (1.0 - dens) * (pow(g0, 6.0) * 0.25 + pow(g0, 60.0) * 0.6)
        * smoothstep(-0.05, 0.1, SunDir.y);

    vec4 fl = flashAt(hit);
    col += fl.rgb * fl.a * (0.18 + 1.05 * (1.0 - dens)) * (0.55 + 0.6 * E) * mix(1.0, 0.6 + 0.6 * lam, pk);
    vec3 fd = hit - Flash.xyz;
    col += FLASH_TINT * Flash.w * FlashInfo.y * exp(-length(fd.xz) / 90.0) * 0.9;
    col += FLASH_TINT * FlashInfo.x * 0.035;

    vec2 sq = DeckUV.zw + rel * (0.55 / 130.0);
    float fs = mpp * 0.55 / 130.0;
    float s = fbm(sq, fs, quality == 0 ? 4 : 5) * 0.65 + ridged(sq * 2.0 + 3.0, fs * 2.0, 3) * 0.35;
    float sa = smoothstep(0.6, 0.74, s + (C - 0.5) * 0.35) * (0.25 + 0.5 * cover) * (1.0 - smoothstep(0.0, 0.05, -y));
    vec3 scud = mix(slate, silver, 0.22) + fl.rgb * fl.a * 0.12;

    float haze = 1.0 - exp(-t / (3600.0 + 2200.0 * (1.0 - CamFrac.w)));
    col = mix(col, scud, sa * (1.0 - haze * 0.6));
    col = mix(col, air, haze);

    float az = atan(dir.z, dir.x);
    vec2 hz = dir.xz / max(length(dir.xz), 1.0e-4);
    float curtain = smoothstep(0.42, 0.75, C + (vnoise(hz * 4.0 + 5.0) - 0.5) * 0.5);
    float streak = vnoise(vec2(az * 407.43665, y * 45.0 + CamBlock.w * 0.9)) * 0.6
        + vnoise(vec2(az * 162.97466 + 3.0, y * 18.0 + CamBlock.w * 0.5)) * 0.4;
    float zone = (1.0 - smoothstep(0.0, 0.18, y)) * smoothstep(-0.07, 0.01, y);
    float shaft = curtain * zone * (0.5 + 0.5 * streak) * CamFrac.w;
    col = mix(col, mix(air * 0.85, slate, 0.3), shaft * 0.85);
    return col;
}

vec3 probeDir(vec2 uv) {
    float y = uv.y * 1.1 - 0.1;
    float a = uv.x * 6.2831853;
    float r = sqrt(max(1.0 - y * y, 0.0));
    return vec3(cos(a) * r, y, sin(a) * r);
}

vec2 probeUV(vec3 d) {
    float a = atan(d.z, d.x) / 6.2831853;
    return vec2(fract(a), clamp((d.y + 0.1) / 1.1, 0.0, 1.0));
}
