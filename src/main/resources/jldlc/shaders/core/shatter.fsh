#version 330

uniform sampler2D SceneSampler;

layout(std140) uniform JldlcShatter {
    mat4 View;
    vec4 Screen;
    vec4 Tint;
    vec4 Light;
    vec4 Params;
};

in vec3 bary;
flat in vec4 edges;
in vec3 worldPos;
in vec3 worldNormal;
in vec2 shard;

out vec4 fragColor;

float edgeLine(float b, float k) {
    float w = max(fwidth(b), 1.0e-4) * k;
    return 1.0 - smoothstep(0.0, w, b);
}

void main() {
    if (worldPos.y > Params.x) {
        discard;
    }
    float vis = shard.y * mix(1.0, Params.w, edges.w) * Tint.a;
    if (vis < 0.004) {
        discard;
    }
    vec3 n = normalize(worldNormal);
    vec3 v = normalize(-worldPos);
    float facing = dot(n, v);
#ifdef BACK
    if (facing > 0.0) {
        discard;
    }
#else
    if (facing < 0.0) {
        discard;
    }
#endif
    if (facing < 0.0) {
        n = -n;
    }
    float ndv = clamp(abs(facing), 0.0, 1.0);
    float fr = pow(1.0 - ndv, 3.0);
    vec2 uv = gl_FragCoord.xy * Screen.zw;
    vec3 nv = mat3(View) * n;
#ifdef BACK
    vec2 off = nv.xy * 0.05;
#else
    vec2 off = nv.xy * 0.03;
#endif
    off.x *= Screen.y * Screen.z;
    vec2 px = 1.6 * Screen.zw;
    vec2 at = uv + off;
    vec3 rf;
    rf.r = texture(SceneSampler, uv + off * 1.08).r;
    rf.g = texture(SceneSampler, at).g;
    rf.b = texture(SceneSampler, uv + off * 0.92).b;
    vec3 soft = texture(SceneSampler, at + vec2(px.x, 0.0)).rgb + texture(SceneSampler, at - vec2(px.x, 0.0)).rgb
        + texture(SceneSampler, at + vec2(0.0, px.y)).rgb + texture(SceneSampler, at - vec2(0.0, px.y)).rgb;
    rf = rf * 0.4 + soft * 0.15;
    vec3 tint = Tint.rgb;
    vec3 h = normalize(Light.xyz + v);
    float sp = pow(max(dot(n, h), 0.0), 70.0);
    vec3 col = rf * mix(vec3(1.0), tint, 0.5) * 0.95;
    col += tint * (0.08 + fr * 0.85) * Light.w;
    col += vec3(1.0, 0.94, 0.86) * sp * 1.3 * Light.w;
    vec3 l = vec3(edgeLine(bary.x, 1.3), edgeLine(bary.y, 1.3), edgeLine(bary.z, 1.3));
    vec3 isCrack = 1.0 - step(0.5, edges.xyz);
    vec3 isBorder = step(0.5, edges.xyz) * (1.0 - step(1.5, edges.xyz));
    float crack = max(max(l.x * isCrack.x, l.y * isCrack.y), l.z * isCrack.z) * shard.x;
    float border = max(max(l.x * isBorder.x, l.y * isBorder.y), l.z * isBorder.z);
    col += mix(tint, vec3(1.0), 0.55) * border * 0.85;
    col += vec3(1.0) * crack * (1.0 - 0.4 * edges.w);
    float sweep = exp(-pow((worldPos.y - Params.y) * 6.0, 2.0));
    col += mix(tint, vec3(1.0), 0.5) * sweep * (0.35 + fr * 0.6);
    float scan = exp(-pow((worldPos.y - Params.x) * 28.0, 2.0));
    col += mix(tint, vec3(1.0), 0.6) * scan * 1.6;
    col += tint * Params.z * 0.8;
    float a = (0.78 + fr * 0.22) * vis;
    a = max(a, max(border, crack) * vis);
#ifdef BACK
    a *= 0.45;
#endif
    fragColor = vec4(col, clamp(a, 0.0, 1.0));
}
