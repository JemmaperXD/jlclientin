#version 330

uniform sampler2D InSampler;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 h = 0.75 / vec2(textureSize(InSampler, 0));
    vec4 sum = texture(InSampler, texCoord + vec2(-h.x * 2.0, 0.0));
    sum += texture(InSampler, texCoord + vec2(-h.x, h.y)) * 2.0;
    sum += texture(InSampler, texCoord + vec2(0.0, h.y * 2.0));
    sum += texture(InSampler, texCoord + vec2(h.x, h.y)) * 2.0;
    sum += texture(InSampler, texCoord + vec2(h.x * 2.0, 0.0));
    sum += texture(InSampler, texCoord + vec2(h.x, -h.y)) * 2.0;
    sum += texture(InSampler, texCoord + vec2(0.0, -h.y * 2.0));
    sum += texture(InSampler, texCoord + vec2(-h.x, -h.y)) * 2.0;
    fragColor = sum / 12.0;
}
