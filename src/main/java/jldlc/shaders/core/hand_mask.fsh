#version 330

// The first-person hands' shape at half size: right after the hands are drawn the depth buffer holds
// nothing else (cleared to 1 before them), so "depth < 1" is the hands. Four taps -> soft coverage.
uniform sampler2D DepthSampler;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 texel = 1.0 / vec2(textureSize(DepthSampler, 0));
    float c = 0.0;
    c += texture(DepthSampler, texCoord + texel * vec2(-0.5, -0.5)).r < 0.99999 ? 1.0 : 0.0;
    c += texture(DepthSampler, texCoord + texel * vec2(0.5, -0.5)).r < 0.99999 ? 1.0 : 0.0;
    c += texture(DepthSampler, texCoord + texel * vec2(-0.5, 0.5)).r < 0.99999 ? 1.0 : 0.0;
    c += texture(DepthSampler, texCoord + texel * vec2(0.5, 0.5)).r < 0.99999 ? 1.0 : 0.0;
    fragColor = vec4(vec3(c * 0.25), 1.0);
}
