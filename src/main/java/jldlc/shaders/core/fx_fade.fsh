#version 330

uniform sampler2D OutlineSampler;
uniform sampler2D OutlineDepthSampler;
uniform sampler2D DepthSampler;
uniform sampler2D BackSampler;

layout(std140) uniform JldlcFx {
    vec4 Screen;
    vec4 Style;
    vec4 Style2;
    vec4 Slots[128];
};

in vec2 texCoord;
out vec4 fragColor;

float linear(float d) {
    float n = 0.05;
    float f = 1024.0;
    return 2.0 * n * f / (f + n - (d * 2.0 - 1.0) * (f - n));
}

void main() {
    ivec2 p = ivec2(gl_FragCoord.xy);
    vec4 c = texelFetch(OutlineSampler, p, 0);
    if (c.a < 0.5) {
        discard;
    }
    ivec3 v = ivec3(c.rgb * 255.0 + 0.5);
    if (v.r != 7 || v.b != 179) {
        discard;
    }
    float opacity = Slots[v.g * 2].a;
    if (opacity > 0.995) {
        discard;
    }
    float own = linear(texelFetch(OutlineDepthSampler, p, 0).r);
    float front = linear(texelFetch(DepthSampler, p, 0).r);
    if (abs(front - own) > 0.02 + own * 0.002) {
        discard;
    }
    fragColor = vec4(texelFetch(BackSampler, p, 0).rgb, 1.0 - opacity);
}
