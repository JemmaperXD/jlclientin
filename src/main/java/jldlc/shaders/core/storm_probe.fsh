#version 330

uniform sampler2D NoiseSampler;
uniform sampler2D ProbeSampler;

#jldlc_include "storm_block.glsl"
#jldlc_include "storm_lib.glsl"

in vec2 texCoord;

out vec4 fragColor;

void main() {
#ifdef BLUR
    vec2 size = vec2(textureSize(ProbeSampler, 0));
    vec2 uv = gl_FragCoord.xy / vec2(128.0, 32.0);
    vec3 acc = vec3(0.0);
    for (int j = -1; j <= 1; j++) {
        for (int i = -2; i <= 2; i++) {
            vec2 o = vec2(float(i) * 1.6, float(j) * 1.6) / size * 2.0;
            vec2 s = vec2(uv.x + o.x, clamp(uv.y + o.y, 0.5 / size.y, 1.0 - 0.5 / size.y));
            acc += textureLod(ProbeSampler, s, 0.0).rgb;
        }
    }
    fragColor = vec4(acc / 15.0, 1.0);
#else
    vec2 uv = gl_FragCoord.xy / vec2(512.0, 128.0);
    vec3 dir = probeDir(uv);
    fragColor = vec4(stormSky(dir, 6.2831853 / 512.0), 1.0);
#endif
}
