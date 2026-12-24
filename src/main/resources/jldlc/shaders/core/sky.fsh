#version 330

// The ShaderSky module: an animated sky painted over every pixel nothing was drawn on (depth 1),
// and blended over far terrain by vanilla's render-distance fog, so the horizon has no seam.

uniform sampler2D DepthSampler;

layout(std140) uniform Fog {
    vec4 FogColor;
    float FogEnvironmentalStart;
    float FogEnvironmentalEnd;
    float FogRenderDistanceStart;
    float FogRenderDistanceEnd;
    float FogSkyEnd;
    float FogCloudsEnd;
};

layout(std140) uniform JldlcSky {
    vec4 Target;  // width, height, 1 / width, 1 / height
    mat4 InvView;
    vec4 Params;  // x: style, y: time, z: brightness, w: how much of the far fog becomes sky
    vec4 Color1;  // rgb, w: noise octaves
    vec4 Color2;  // rgb, w: stars
};

in vec2 texCoord;
flat in mat4 invProj;

out vec4 fragColor;

#jldlc_include "sky_lib.glsl"

float linearFog(float d, float start, float end) {
    return clamp((d - start) / max(end - start, 1.0e-3), 0.0, 1.0);
}

void main() {
    float depth = texelFetch(DepthSampler, ivec2(gl_FragCoord.xy), 0).r;
    vec2 ndc = texCoord * 2.0 - 1.0;
    float alpha = 1.0;
    vec3 dir;
    if (depth >= 1.0) {
        vec4 v = invProj * vec4(ndc, 0.0, 1.0);
        dir = normalize(mat3(InvView) * (v.xyz / v.w));
    } else {
        if (Params.w <= 0.0) {
            discard;
        }
        vec4 v = invProj * vec4(ndc, depth * 2.0 - 1.0, 1.0);
        vec3 rel = mat3(InvView) * (v.xyz / v.w);
        // vanilla's own fog amount, so whatever it has faded into the fog colour fades into the sky instead
        // (not the close fogs: under water, blindness, powder snow)
        float far = linearFog(max(length(rel.xz), abs(rel.y)), FogRenderDistanceStart, FogRenderDistanceEnd);
        float air = linearFog(length(rel), FogEnvironmentalStart, FogEnvironmentalEnd) * step(96.0, FogEnvironmentalEnd);
        alpha = max(far, air) * FogColor.a * Params.w;
        if (alpha <= 0.004) {
            discard;
        }
        dir = normalize(rel);
    }
    vec3 col = skyColor(dir, int(Params.x + 0.5), Params.y, Color1.rgb, Color2.rgb, int(Color1.w + 0.5), Color2.w);
    fragColor = vec4(col * Params.z + skyDither(gl_FragCoord.xy), alpha);
}
