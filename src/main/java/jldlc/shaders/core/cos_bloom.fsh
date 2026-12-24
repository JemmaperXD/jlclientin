#version 330

uniform sampler2D InSampler;

layout(std140) uniform JldlcGlow {
    mat4 View;
    vec4 Params;
};

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 h = 0.5 / vec2(textureSize(InSampler, 0));
    vec3 g = texture(InSampler, texCoord).rgb * 4.0;
    g += texture(InSampler, texCoord + vec2(h.x, h.y)).rgb;
    g += texture(InSampler, texCoord + vec2(-h.x, h.y)).rgb;
    g += texture(InSampler, texCoord + vec2(h.x, -h.y)).rgb;
    g += texture(InSampler, texCoord + vec2(-h.x, -h.y)).rgb;
    g /= 8.0;
    vec3 c = g * Params.x * 0.66;
    float peak = max(c.r, max(c.g, c.b));
    c *= 1.0 / (1.0 + max(peak - 0.75, 0.0) * 0.7);
    fragColor = vec4(c, 1.0);
}
