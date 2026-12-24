#version 330

uniform sampler2D SceneSampler;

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

out vec4 fragColor;

float luma(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

vec3 coldGrade(vec3 c, float k) {
    if (k <= 0.0) {
        return c;
    }
    float l = luma(c);
    float mx = max(c.r, max(c.g, c.b));
    float warm = clamp((c.r + c.g * 0.5 - c.b * 1.5) / max(mx, 0.04), 0.0, 1.0);
    float green = clamp((c.g - max(c.r, c.b)) / max(mx, 0.04) * 3.0, 0.0, 1.0);
    c = mix(c, vec3(l), k * (0.2 + 0.35 * max(warm, green)));
    float sh = 1.0 - smoothstep(0.0, 0.42, l);
    float hi = smoothstep(0.5, 0.95, l);
    vec3 tint = mix(mix(vec3(0.91, 0.95, 1.07), vec3(0.82, 0.88, 1.13), sh), vec3(0.97, 0.99, 1.03), hi);
    c *= mix(vec3(1.0), tint, k);
    c += vec3(0.006, 0.012, 0.024) * k * sh;
    c = clamp(c, 0.0, 1.0);
    return mix(c, c * c * (3.0 - 2.0 * c), 0.15 * k);
}

void main() {
    vec3 c = texelFetch(SceneSampler, ivec2(gl_FragCoord.xy), 0).rgb;
    float dither = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5;
    fragColor = vec4(clamp(coldGrade(c, Winter.y) + dither / 255.0, 0.0, 1.0), 1.0);
}
