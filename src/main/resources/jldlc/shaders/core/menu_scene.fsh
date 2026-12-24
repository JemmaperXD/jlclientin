#version 330

// The animated backgrounds of the intro and the main menu: a picture covering the screen with a slow
// camera, optionally water that really falls (a waterfall column) and a pool that ripples and steams,
// and a blurred copy blended in for menus over it. Picture and target are in GUI orientation (v = 0 at
// the top), like wall_photo.fsh.

uniform sampler2D InSampler;
uniform sampler2D BlurSampler;

layout(std140) uniform JldlcScene {
    vec4 Target;   // width, height, target aspect, picture aspect
    vec4 View;     // zoom, pan x, pan y (picture uv), blur 0..1
    vec4 Params;   // time, motion 0..1, dim 0..1, grain
    vec4 Fall;     // waterfall in picture uv: top x, top y, bottom x, bottom y (top y >= bottom y: none)
    vec4 Pool;     // pool: x0, y0, x1, y1
    vec4 Tint;     // rgb multiplied in, a: how much
    vec4 Shape;    // the fall: centre x halfway down, half width at the top, half width at the bottom (uv x)
    vec4 Logo;     // a logo video: its centre (target uv), its height (target heights), where its fade starts
    vec4 Fill;     // rgb: the colour around a logo video; a: 1 = the picture is a logo video
};

in vec2 texCoord;
out vec4 fragColor;

#jldlc_include "sky_lib.glsl"

float box(vec2 p, vec4 r, float soft) {
    if (r.x >= r.z) {
        return 0.0;
    }
    vec2 lo = smoothstep(r.xy - soft, r.xy + soft, p);
    vec2 hi = 1.0 - smoothstep(r.zw - soft, r.zw + soft, p);
    return lo.x * lo.y * hi.x * hi.y;
}

vec3 pic(vec2 p, float blur) {
    p = clamp(p, 0.0005, 0.9995);
    vec3 sharp = texture(InSampler, p).rgb;
    if (blur <= 0.001) {
        return sharp;
    }
    return mix(sharp, texture(BlurSampler, p).rgb, blur);
}

float luma(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

// the centre of the falling water at s (0 the lip .. 1 the pool): a parabola through the top, Shape.x and the bottom
float fallX(float s) {
    return Fall.x * (1.0 - s) * (1.0 - 2.0 * s) + Shape.x * 4.0 * s * (1.0 - s) + Fall.z * s * (2.0 * s - 1.0);
}

// Water really falling down the column: the picture's own water is carried down along the curve (two
// phases cross-fading), streaks of foam race down it, faster and longer the lower they are (gravity:
// a streak reaches s after a time ~ sqrt(s)), the edges fray into spray.
vec3 waterfall(vec3 col, vec2 p, float t, float k, float blur) {
    float span = Fall.w - Fall.y;
    float s = (p.y - Fall.y) / span;
    if (s < -0.06 || s > 1.1) {
        return col;
    }
    float sc = clamp(s, 0.0, 1.0);
    float cx = fallX(sc);
    float hw = mix(Shape.y, Shape.z, sqrt(sc));
    float tf = mod(t, 400.0);
    float tau = sqrt(sc + 0.015);
    float v = tau * 3.2 - tf * 1.45;
    // streaks wander a little sideways
    float across = (p.x - cx) / hw;
    float a = across + (valueNoise(vec3(v * 1.6, across * 0.7, tf * 0.11)) - 0.5) * 0.35;
    float body = (1.0 - smoothstep(0.8, 1.3, abs(across))) * smoothstep(-0.06, 0.03, s) * (1.0 - smoothstep(0.98, 1.1, s));
    if (body <= 0.001) {
        return col;
    }
    float water = smoothstep(0.075, 0.24, luma(col)) * body * k;

    // the picture carried down along the curve
    float dxdy = (fallX(min(1.0, sc + 0.02)) - fallX(max(0.0, sc - 0.02))) / (0.04 * span);
    vec2 along = vec2(dxdy, 1.0);
    float ph0 = fract(tf * 1.1);
    float ph1 = fract(tf * 1.1 + 0.5);
    float len = 0.035 * (0.5 + sc);
    vec3 c0 = pic(p - along * ph0 * len, blur);
    vec3 c1 = pic(p - along * ph1 * len, blur);
    vec3 carried = mix(c1, c0, 1.0 - abs(ph0 * 2.0 - 1.0));
    vec3 w = mix(col, carried, 0.75);

    // streaks: broad bands, finer threads, specks of foam
    float n1 = valueNoise(vec3(a * 4.5, v * 6.0, tf * 0.12));
    float n2 = valueNoise(vec3(a * 10.0 + 5.1, v * 14.0, tf * 0.25));
    float n3 = valueNoise(vec3(a * 24.0 + 9.7, v * 30.0, 0.5));
    float streak = n1 * 0.5 + n2 * 0.32 + n3 * 0.18;
    float lit = luma(w);
    w *= 0.68 + 0.7 * streak;
    float foam = smoothstep(0.56, 0.86, streak) * smoothstep(0.1, 0.3, lit);
    w += vec3(0.72, 0.86, 1.0) * foam * 0.3;
    // the core of the column is denser and brighter, the lip catches light
    w += vec3(0.5, 0.68, 0.9) * (1.0 - abs(across)) * 0.05 * smoothstep(0.1, 0.3, lit);
    col = mix(col, w, water);

    // spray off the edges, not tied to the picture's water
    float edge = smoothstep(0.55, 1.05, abs(across)) * (1.0 - smoothstep(1.05, 1.9, abs(across)));
    float spray = valueNoise(vec3(across * 9.0, v * 11.0, tf * 0.6));
    spray = smoothstep(0.55, 0.95, spray) * edge * smoothstep(0.05, 0.6, sc) * body;
    col += vec3(0.55, 0.7, 0.88) * spray * 0.14 * k;
    return col;
}

// where the water lands: churning foam, rings running out over the pool, mist rising
vec3 impact(vec3 col, vec2 p, float t, float k, float blur) {
    float tf = mod(t, 400.0);
    vec2 hit = vec2(Fall.z, Fall.w);
    vec2 d = vec2((p.x - hit.x) * Target.w, p.y - hit.y);
    float r = length(d * vec2(1.0, 2.4));
    float churn = 1.0 - smoothstep(0.02, 0.16, r);
    if (churn > 0.001) {
        float boil = fbm(vec3(d * vec2(26.0, 40.0) + vec2(0.0, tf * 0.9), tf * 0.7), 3);
        col += vec3(0.62, 0.78, 0.95) * smoothstep(0.45, 0.8, boil) * churn * 0.28 * k * smoothstep(0.08, 0.25, luma(col));
    }
    // a plume of mist above the hit, wider the higher it climbs
    float up = -d.y;
    if (up > -0.04 && up < 0.42) {
        float width = 0.05 + up * 0.55;
        float plume = exp(-(d.x * d.x) / (width * width)) * smoothstep(-0.04, 0.04, up) * (1.0 - smoothstep(0.12, 0.42, up));
        vec3 mp = vec3(d.x * 7.0, d.y * 5.0 + tf * 0.22, tf * 0.06);
        float mist = fbm(mp, 4);
        col += vec3(0.6, 0.73, 0.88) * smoothstep(0.35, 0.8, mist) * plume * 0.3 * k;
    }
    return col;
}

// The Jldlc logo videos: the square picture placed whole (the F where the menu wants it), breathing a
// little, its edge dissolving in a circle into the colour of its own background, so it has no frame.
vec3 logoVideo(vec2 uv, float t, float k, float blur) {
    vec2 d = (uv - Logo.xy) * vec2(Target.z, 1.0) / Logo.z;
    d /= 1.0 + k * 0.012 * sin(t * 0.13);
    vec2 p = d * vec2(1.0 / Target.w, 1.0) + 0.5;
    float m = 1.0 - smoothstep(Logo.w, 0.5, length(d));
    vec3 col = Fill.rgb;
    if (m > 0.001) {
        col = mix(Fill.rgb, pic(p, blur), m);
    }
    return col;
}

void main() {
    float t = Params.x;
    float k = Params.y;
    float blur = View.w;
    vec2 uv = texCoord;

    if (Fill.a > 0.5) {
        vec3 col = logoVideo(uv, t, k, blur);
        col *= 1.0 - Params.z;
        // a softer vignette on the white one: grey corners would look dirty
        vec2 v = uv - 0.5;
        float vig = luma(Fill.rgb) > 0.5 ? 0.1 : 0.32;
        col *= 1.0 - vig * smoothstep(0.25, 0.85, dot(v, v) * 2.2);
        col += (hash21(uv * Target.xy + fract(t) * 91.0) - 0.5) * Params.w / 255.0;
        fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
        return;
    }

    // cover the screen with the picture, then zoom about the centre + pan
    vec2 scale = Target.z > Target.w ? vec2(1.0, Target.w / Target.z) : vec2(Target.z / Target.w, 1.0);
    float zoom = View.x * (1.0 + k * 0.018 * sin(t * 0.13));
    vec2 p = (uv - 0.5) * scale / zoom + 0.5 + View.yz;
    p += k * 0.004 * vec2(sin(t * 0.071), cos(t * 0.053));
    // air that moves a little
    vec2 q = vec2(p.x * Target.w, p.y) * 3.0;
    p += (vec2(valueNoise(vec3(q, t * 0.1)), valueNoise(vec3(q + 17.3, t * 0.1))) - 0.5) * 0.0025 * k;

    vec3 col = pic(p, blur);

    bool hasFall = Fall.y < Fall.w;
    if (hasFall) {
        col = waterfall(col, p, t, k, blur);
    }

    // the pool: rings from where the water lands and a lapping surface, glints, mist rising from it
    float pool = box(p, Pool, 0.03);
    if (pool > 0.001) {
        float tf = mod(t, 400.0);
        vec2 off = vec2(0.0);
        if (hasFall) {
            vec2 d = vec2((p.x - Fall.z) * Target.w, (p.y - Fall.w) * 2.4);
            float rr = length(d);
            off += normalize(d + 1e-5) * sin(rr * 110.0 - tf * 4.2) * 0.0016 * exp(-rr * 4.0);
        }
        float r = sin(p.y * 260.0 - tf * 2.4 + valueNoise(vec3(p * 30.0, tf * 0.3)) * 5.0);
        off.x += r * 0.0012;
        vec3 rippled = pic(p + off, blur);
        col = mix(col, rippled, pool * k);
        float glint = smoothstep(0.82, 1.0, valueNoise(vec3(p.x * 90.0, p.y * 180.0, t * 1.3)));
        col += vec3(0.7, 0.85, 1.0) * glint * 0.18 * pool * k * smoothstep(0.2, 0.5, luma(col));
    }
    float steam = box(p, vec4(Pool.x, Pool.y - 0.18, Pool.z, Pool.w), 0.07);
    if (steam > 0.001) {
        vec2 mp = vec2(p.x * Target.w * 2.5, p.y * 3.0);
        float mist = fbm(vec3(mp + vec2(t * 0.03, t * 0.07), t * 0.05), 4);
        float rise = smoothstep(Pool.y - 0.18, Pool.y + 0.06, p.y);
        col += vec3(0.62, 0.75, 0.88) * smoothstep(0.4, 0.85, mist) * 0.22 * steam * rise * k;
    }
    if (hasFall) {
        col = impact(col, p, t, k, blur);
    }

    // light breathing, tint (season grade), dim for text over it
    col *= 1.0 + 0.025 * k * sin(t * 0.37);
    col = mix(col, col * Tint.rgb, Tint.a);
    col *= 1.0 - Params.z;
    // a vignette
    vec2 v = uv - 0.5;
    col *= 1.0 - 0.32 * smoothstep(0.25, 0.85, dot(v, v) * 2.2);
    // a little grain against banding in dark gradients
    col += (hash21(uv * Target.xy + fract(t) * 91.0) - 0.5) * Params.w / 255.0;
    fragColor = vec4(max(col, 0.0), 1.0);
}
