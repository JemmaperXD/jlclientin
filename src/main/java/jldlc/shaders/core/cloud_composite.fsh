#version 330

uniform sampler2D CloudSampler;
uniform sampler2D RaysSampler;
uniform sampler2D DepthSampler;
uniform sampler2D CloudNoise;
uniform sampler2D CloudWeather;
uniform sampler2D HeightSampler;

in vec2 texCoord;
flat in mat4 invProj;

out vec4 fragColor;

#jldlc_include "cloud_lib.glsl"

float groundShadow(ivec2 full, float depth) {
    if (Look.x <= 0.001 || depth >= 1.0 || SunDir.w <= 0.001) {
        return 0.0;
    }
    vec2 ndc = (vec2(full) + 0.5) / Target.zw * 2.0 - 1.0;
    vec4 v = invProj * vec4(ndc, depth * 2.0 - 1.0, 1.0);
    vec3 rel = mat3(InvView) * (v.xyz / v.w);
    vec3 local = CamBlock.xyz + rel;
    float top = groundTop(local.xz);
    if (top > -1.0e5 && local.y < top - 1.5) {
        return 0.0;
    }
    float od = shadowDepth(Camera.xyz + rel, 2);
    return (1.0 - exp(-od * EXT)) * Look.x * SunDir.w * (1.0 - SunColor.w);
}

void main() {
    ivec2 full = ivec2(gl_FragCoord.xy);
    float depth = texelFetch(DepthSampler, full, 0).r;
    vec4 cloud = texelFetch(CloudSampler, full, 0);
    cloud.rgb *= 2.0;
    vec2 uv = gl_FragCoord.xy / Target.zw;
    vec2 px = 0.5 / Target.xy;
    float rays = (textureLod(RaysSampler, uv + vec2(px.x, px.y), 0.0).r
        + textureLod(RaysSampler, uv + vec2(-px.x, px.y), 0.0).r
        + textureLod(RaysSampler, uv + vec2(px.x, -px.y), 0.0).r
        + textureLod(RaysSampler, uv + vec2(-px.x, -px.y), 0.0).r);
    vec3 rayCol = SunColor.rgb * SunDir.w * rays * Shafts.w * 0.5;
    float shadow = groundShadow(full, depth) * (1.0 - cloud.a);
    float alpha = clamp(1.0 - (1.0 - cloud.a) * (1.0 - shadow), 0.0, 1.0);
    fragColor = vec4(cloud.rgb + rayCol, alpha);
}
