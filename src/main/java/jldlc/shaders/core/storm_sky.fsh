#version 330

uniform sampler2D DepthSampler;
uniform sampler2D NoiseSampler;
uniform sampler2D HalfSampler;

layout(std140) uniform Projection {
    mat4 ProjMat;
};

#jldlc_include "storm_block.glsl"
#jldlc_include "storm_lib.glsl"

in vec2 texCoord;
flat in mat4 invProj;

out vec4 fragColor;

float skyDepth(ivec2 p) {
    return texelFetch(DepthSampler, clamp(p, ivec2(0), ivec2(Target.xy) - 1), 0).r;
}

void main() {
#ifdef COMPOSITE
    ivec2 px = ivec2(gl_FragCoord.xy);
    if (texelFetch(DepthSampler, px, 0).r < 1.0) {
        discard;
    }
    ivec2 size = textureSize(HalfSampler, 0);
    vec2 hp = gl_FragCoord.xy * 0.5 - 0.5;
    ivec2 b = ivec2(floor(hp));
    vec2 f = hp - vec2(b);
    vec3 acc = vec3(0.0);
    float wsum = 0.0;
    for (int j = 0; j <= 1; j++) {
        for (int i = 0; i <= 1; i++) {
            vec4 t = texelFetch(HalfSampler, clamp(b + ivec2(i, j), ivec2(0), size - 1), 0);
            float w = (i == 1 ? f.x : 1.0 - f.x) * (j == 1 ? f.y : 1.0 - f.y) * t.a + 1.0e-5 * t.a;
            acc += t.rgb * w;
            wsum += w;
        }
    }
    if (wsum <= 0.0) {
        discard;
    }
    vec3 c = acc / wsum;
    float dither = ign(gl_FragCoord.xy) - 0.5;
    fragColor = vec4(clamp(c + dither / 255.0, 0.0, 1.0), 1.0);
#else
    ivec2 hp = ivec2(gl_FragCoord.xy);
    ivec2 full = hp * 2;
    float d = max(max(skyDepth(full), skyDepth(full + ivec2(1, 0))),
        max(skyDepth(full + ivec2(0, 1)), skyDepth(full + ivec2(1, 1))));
    if (d < 1.0) {
        fragColor = vec4(0.0);
        return;
    }
    vec2 center = vec2(full) + 1.0;
    vec2 ndc = center * Target.zw * 2.0 - 1.0;
    vec4 v = invProj * vec4(ndc, 1.0, 1.0);
    vec3 dir = normalize(mat3(InvView) * normalize(v.xyz / v.w));
    float pixelAngle = 4.0 / (ProjMat[1][1] * Target.y);
    float noise = ign(gl_FragCoord.xy + vec2(17.0, 31.0)) - 0.5;
    fragColor = vec4(stormSky(dir, pixelAngle) + noise / 255.0, 1.0);
#endif
}
