#version 330

// A menu wallpaper photo brought to life: a slow camera (breathing zoom + drift), air that flows a
// little, a sheen of light crossing now and then, and glowing dust rising in front of it.
// Picture and target are both in GUI orientation (row 0 = top), so sampling is 1:1.

uniform sampler2D InSampler;

layout(std140) uniform JldlcWall {
    vec4 Target;  // width, height, aspect, unused
    vec4 Params;  // x: style (0 here), y: time, z: motion 0..1, w: particles on
    vec4 Color1;  // rgb: dust tint
    vec4 Color2;
};

in vec2 texCoord;
out vec4 fragColor;

#jldlc_include "sky_lib.glsl"

float dust(vec2 uv, float t, float scale, float speed, float seed) {
    vec2 g = vec2(uv.x * Target.z, uv.y) * scale;
    g.y += t * speed;                       // rows scroll down the grid: the dust rises
    g.x += sin(t * 0.23 + seed) * 0.35;
    vec2 id = floor(g);
    if (hash21(id + seed * 7.7) < 0.6) {
        return 0.0;
    }
    vec2 r = hash22(id + seed);
    vec2 f = fract(g) - 0.5 - (r - 0.5) * 0.6;
    f.x += sin(t * (0.4 + r.x) + r.y * 6.28) * 0.08;
    float size = mix(0.035, 0.11, r.x * r.x);
    float twinkle = 0.5 + 0.5 * sin(t * (0.8 + r.y * 1.7) + r.x * 40.0);
    return (1.0 - smoothstep(0.0, size, length(f))) * twinkle;
}

void main() {
    float t = Params.y;
    float k = Params.z;
    vec2 uv = texCoord;

    float zoom = 1.0 + k * (0.055 + 0.02 * sin(t * 0.11));
    vec2 p = (uv - 0.5) / zoom + 0.5 + (0.5 - 0.5 / zoom) * 0.9 * vec2(sin(t * 0.083), cos(t * 0.061));
    vec2 q = vec2(p.x * Target.z, p.y) * 3.0;
    p += (vec2(valueNoise(vec3(q, t * 0.12)), valueNoise(vec3(q + 17.3, t * 0.12))) - 0.5) * 0.006 * k;
    vec3 col = texture(InSampler, clamp(p, 0.0, 1.0)).rgb;

    // a soft band of light crossing every 14 seconds
    float phase = fract(t / 14.0);
    float x = uv.x + uv.y * 0.35 - (phase * 2.4 - 0.7);
    float sweep = exp(-x * x * 16.0) * smoothstep(0.0, 0.1, phase) * (1.0 - smoothstep(0.9, 1.0, phase));
    col += (col * 0.22 + 0.03) * sweep * k;

    if (Params.w > 0.5) {
        float d = dust(uv, t, 5.0, 0.05, 1.0) * 0.5 + dust(uv, t, 9.0, 0.08, 2.0) * 0.4
            + dust(uv, t, 15.0, 0.12, 3.0) * 0.3;
        col += mix(Color1.rgb, vec3(1.0), 0.55) * d * 0.4 * k;
    }

    col *= 1.0 + 0.035 * k * sin(t * 0.4);
    fragColor = vec4(col, 1.0);
}
