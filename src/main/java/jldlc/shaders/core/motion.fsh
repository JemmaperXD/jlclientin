#version 330

uniform sampler2D InSampler;
uniform sampler2D DepthSampler;

layout(std140) uniform Projection {
    mat4 ProjMat;
};

layout(std140) uniform JldlcMotion {
    vec4 Target;
    mat4 InvView;
    mat4 PrevView;
    vec4 CamDelta;
    vec4 Params;
};

in vec2 texCoord;
flat in mat4 invProj;

out vec4 fragColor;

float ign(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

vec2 motion(ivec2 p) {
    float depth = texelFetch(DepthSampler, p, 0).r;
    vec2 ndc = texCoord * 2.0 - 1.0;
    vec4 view;
    vec3 world;
    if (depth >= 1.0) {
        vec4 v = invProj * vec4(ndc, 0.0, 1.0);
        view = vec4(v.xyz / v.w, 0.0);
        world = mat3(InvView) * view.xyz;
    } else {
        vec4 v = invProj * vec4(ndc, depth * 2.0 - 1.0, 1.0);
        view = vec4(v.xyz / v.w, 1.0);
        world = mat3(InvView) * view.xyz + CamDelta.xyz;
    }
    vec4 a = ProjMat * view;
    vec4 b = ProjMat * vec4(mat3(PrevView) * world, view.w);
    if (a.w < 1.0e-4 || b.w < 1.0e-4) {
        return vec2(0.0);
    }
    vec2 d = (a.xy / a.w - b.xy / b.w) * 0.5 * Target.xy;
    float len = length(d);
    if (len < 1.0e-3) {
        return vec2(0.0);
    }
    return d * (Params.x * (1.0 - exp(-len / Params.x)) / len);
}

void main() {
    ivec2 p = ivec2(gl_FragCoord.xy);
    vec2 v = motion(p);
    float len = length(v);
    if (len < 0.5) {
        fragColor = texture(InSampler, texCoord);
        return;
    }
    int n = int(clamp(ceil(sqrt(len) * Params.z), 2.0, Params.y));
    float fn = float(n);
    vec2 span = v * Target.zw;
    vec4 sum = vec4(0.0);
#ifdef FINE
    float jitter = ign(gl_FragCoord.xy) - 0.5;
    for (int i = 0; i < n; i++) {
        float t = ((float(i) + 0.5 + jitter) / fn - 0.5) / fn;
        sum += texture(InSampler, texCoord + span * t);
    }
    fragColor = sum / fn;
#else
    float total = 0.0;
    for (int i = 0; i < n; i++) {
        float t = (float(i) + 0.5) / fn - 0.5;
        float w = 1.0 - 2.2 * t * t;
        sum += texture(InSampler, texCoord + span * t) * w;
        total += w;
    }
    fragColor = sum / total;
#endif
}
