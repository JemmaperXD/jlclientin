#version 330

uniform sampler2D InSampler;
uniform sampler2D BaseSampler;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 h = 0.75 / vec2(textureSize(InSampler, 0));
    vec3 sum = texture(InSampler, texCoord + vec2(-h.x * 2.0, 0.0)).rgb;
    sum += texture(InSampler, texCoord + vec2(-h.x, h.y)).rgb * 2.0;
    sum += texture(InSampler, texCoord + vec2(0.0, h.y * 2.0)).rgb;
    sum += texture(InSampler, texCoord + vec2(h.x, h.y)).rgb * 2.0;
    sum += texture(InSampler, texCoord + vec2(h.x * 2.0, 0.0)).rgb;
    sum += texture(InSampler, texCoord + vec2(h.x, -h.y)).rgb * 2.0;
    sum += texture(InSampler, texCoord + vec2(0.0, -h.y * 2.0)).rgb;
    sum += texture(InSampler, texCoord + vec2(-h.x, -h.y)).rgb * 2.0;
    vec3 wide = sum / 12.0;
    vec3 base = texture(BaseSampler, texCoord).rgb;
    fragColor = vec4(base + wide, 1.0);
}
