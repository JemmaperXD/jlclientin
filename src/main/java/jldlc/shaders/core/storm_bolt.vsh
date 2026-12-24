#version 330

layout(std140) uniform Projection {
    mat4 ProjMat;
};

#jldlc_include "storm_block.glsl"

flat out vec4 box;

void main() {
    int count = int(BoltInfo.x + 0.5);
    float s = FlashInfo.w;
    vec2 lo = vec2(1.0e9);
    vec2 hi = vec2(-1.0e9);
    bool found = false;
    for (int i = 0; i < 80; i++) {
        if (i >= count) {
            break;
        }
        for (int e = 0; e < 2; e++) {
            vec3 w = e == 0 ? BoltA[i].xyz : BoltB[i].xyz;
            vec4 clip = ProjMat * vec4(w * s, 1.0);
            if (clip.w <= 0.5) {
                continue;
            }
            vec2 px = (clip.xy / clip.w * 0.5 + 0.5) * Target.xy;
            lo = min(lo, px);
            hi = max(hi, px);
            found = true;
        }
    }
    float margin = BoltInfo.y * 3.0 + 8.0;
    lo = max(lo - margin, vec2(0.0));
    hi = min(hi + margin, Target.xy);
    if (!found || FlashInfo.y <= 0.002 || hi.x <= lo.x || hi.y <= lo.y) {
        gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
        box = vec4(0.0);
        return;
    }
    int corner = gl_VertexID % 6;
    vec2 c = corner == 0 ? vec2(0.0, 0.0) : corner == 1 ? vec2(1.0, 0.0) : corner == 2 ? vec2(1.0, 1.0)
        : corner == 3 ? vec2(0.0, 0.0) : corner == 4 ? vec2(1.0, 1.0) : vec2(0.0, 1.0);
    vec2 p = mix(lo, hi, c);
    gl_Position = vec4(p * Target.zw * 2.0 - 1.0, 0.0, 1.0);
    box = vec4(lo, hi);
}
