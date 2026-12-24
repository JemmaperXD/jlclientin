#version 330

uniform sampler2D CloudSampler;
uniform sampler2D DepthSampler;
uniform sampler2D CloudNoise;
uniform sampler2D CloudWeather;
uniform sampler2D HeightSampler;

in vec2 texCoord;
flat in mat4 invProj;

out vec4 fragColor;

#jldlc_include "cloud_lib.glsl"

float source(vec2 uv, vec3 L) {
    if (uv.x < 0.0 || uv.y < 0.0 || uv.x > 1.0 || uv.y > 1.0) {
        return 0.0;
    }
    ivec2 fp = min(ivec2(uv * Target.zw), ivec2(Target.zw) - 1);
    if (texelFetch(DepthSampler, fp, 0).r < 1.0) {
        return 0.0;
    }
    float clear = 1.0 - textureLod(CloudSampler, uv, 0.0).a;
    float c = max(dot(viewDir(uv * Target.zw), L), 0.0);
    float c2 = c * c;
    float c8 = c2 * c2;
    c8 *= c8;
    float c32 = c8 * c8;
    c32 *= c32;
    float c128 = c32 * c32;
    c128 *= c128;
    float c256 = c128 * c128;
    return clear * (c256 * 0.8 + c32 * 0.16);
}

void main() {
    if (Shafts.w <= 0.001 || SunDir.w <= 0.001) {
        fragColor = vec4(0.0);
        return;
    }
    vec3 L = SunDir.xyz;
    vec3 Lv = transpose(mat3(InvView)) * L;
    vec4 sc = ProjMat * vec4(Lv, 0.0);
    vec3 forward = mat3(InvView) * vec3(0.0, 0.0, -1.0);
    float facing = smoothstep(-0.1, 0.35, dot(forward, L));
    if (sc.w <= 1.0e-4 || facing <= 0.0) {
        fragColor = vec4(0.0);
        return;
    }
    vec2 sun = sc.xy / sc.w * 0.5 + 0.5;
    vec2 uv = (gl_FragCoord.xy) / Target.xy;
    vec2 delta = sun - uv;
    float aspect = Target.z / Target.w;
    float len = length(delta * vec2(aspect, 1.0));
    float reach = 0.85;
    if (len > reach) {
        delta *= reach / len;
    }
    vec2 reachEnd = uv + delta - sun;
    if (length(reachEnd * vec2(aspect, 1.0)) > 0.75) {
        fragColor = vec4(0.0);
        return;
    }
    int n = int(March.w);
    float jitter = fract(ign(gl_FragCoord.xy) + Frame.x * 0.6180339);
    vec2 stepUv = delta / float(n);
    float sum = 0.0;
    float decay = 1.0;
    float norm = 0.0;
    for (int i = 0; i < 64; i++) {
        if (i >= n) {
            break;
        }
        vec2 p = uv + stepUv * (float(i) + jitter);
        sum += source(p, L) * decay;
        norm += decay;
        decay *= 0.965;
    }
    float rays = sum / max(norm, 1.0) * facing;
    float n2 = (fract(ign(gl_FragCoord.xy + vec2(3.0, 7.0)) + Frame.x * 0.5698403) - 0.5) / 255.0;
    fragColor = vec4(vec3(rays * 0.25 + n2), 1.0);
}
