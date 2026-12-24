#version 330

uniform sampler2D SceneSampler;

#jldlc_include "storm_block.glsl"

out vec4 fragColor;

float luma(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

void main() {
    ivec2 px = ivec2(gl_FragCoord.xy);
    vec3 c = texelFetch(SceneSampler, px, 0).rgb;
    float k = Grade.y;
    float day = Light.x;
    float l = luma(c);
    float mx = max(c.r, max(c.g, c.b));
    float green = clamp((c.g - max(c.r, c.b)) / max(mx, 0.04) * 3.0, 0.0, 1.0);
    float warm = clamp((c.r + c.g * 0.4 - c.b * 1.4) / max(mx, 0.04), 0.0, 1.0);
    c = mix(c, vec3(l), k * (0.2 + 0.22 * green + 0.12 * warm));
    c *= 1.0 - k * 0.1 * day;
    float sh = 1.0 - smoothstep(0.0, 0.45, l);
    float hi = smoothstep(0.55, 1.0, l);
    vec3 tint = mix(mix(vec3(0.95, 0.985, 1.035), vec3(0.85, 0.93, 1.1), sh), vec3(1.0, 0.995, 1.0), hi);
    c *= mix(vec3(1.0), tint, k);
    c = clamp(c, 0.0, 1.0);
    c = mix(c, c * c * (3.0 - 2.0 * c), 0.22 * k);
    c = mix(c, pow(c, vec3(1.08)), k * (0.4 + 0.6 * day));
    c += vec3(0.004, 0.008, 0.016) * k * sh;
    c += vec3(0.012, 0.016, 0.028) * (1.0 - day) * (1.0 - smoothstep(0.0, 0.3, l)) * (0.4 + 0.6 * k);
    float f = FlashInfo.x;
    c += (c * 0.22 + vec3(0.78, 0.83, 1.0) * 0.018) * f;
    vec2 q = gl_FragCoord.xy * Target.zw - 0.5;
    q.x *= Target.x * Target.w;
    float vig = smoothstep(0.35, 0.95, length(q) * 1.15);
    c *= 1.0 - Grade.w * vig * vig;
    float dither = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5;
    fragColor = vec4(clamp(c + dither / 255.0, 0.0, 1.0), 1.0);
}
